package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppAuthRepository
import com.nativelap.eumshoppingmall.core.domain.AuthResult
import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.RefreshFailureDisposition
import com.nativelap.eumshoppingmall.core.network.refreshFailureDisposition
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

class AppAuthRepositoryImpl(
    private val remote: AppAuthRemoteDataSource,
    private val tokenStore: SecureTokenStore,
    private val sessionExpiredEvents: SessionExpiredEventBus,
) : AppAuthRepository {
    private val sessionMutex = Mutex()

    override suspend fun login(email: String, password: CharArray): AuthResult = sessionMutex.withLock {
        try {
            remote.login(email, password.concatToString()).toDomainAndSave()
        } finally {
            password.fill('\u0000')
        }
    }

    override suspend fun socialLogin(provider: String, providerToken: String): AuthResult = sessionMutex.withLock {
        remote.socialLogin(provider, providerToken).toDomainAndSave()
    }

    override suspend fun completeSocialSignup(
        signupToken: String,
        name: String,
        phone: String,
        termsAgreed: Boolean,
        privacyAgreed: Boolean,
        marketingAgreed: Boolean,
    ): AuthResult = sessionMutex.withLock {
        remote.socialSignup(
            ApiSocialSignupRequest(signupToken, name, phone, termsAgreed, privacyAgreed, marketingAgreed),
        ).toDomainAndSave()
    }

    override suspend fun refreshSession(expectedGeneration: Long?): Boolean = sessionMutex.withLock {
        if (expectedGeneration != null && tokenStore.accessTokenSnapshot()?.generation != expectedGeneration) return@withLock false
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: return@withLock false
        val currentRefresh = tokenStore.refreshToken()
        if (currentRefresh == null) {
            tokenStore.clear()
            sessionExpiredEvents.emit(generation)
            return@withLock false
        }
        try {
            val refreshed = remote.refresh(currentRefresh)
            if (refreshed.signupRequired) {
                if (tokenStore.clearIfRefreshTokenMatches(currentRefresh)) sessionExpiredEvents.emit(generation)
                return@withLock false
            }
            val tokens = refreshed.toSessionTokens()
            val saved = try {
                tokenStore.saveRefreshedSession(currentRefresh, tokens)
            } catch (failure: Exception) {
                revokeRotatedSession(tokens)
                throw failure
            }
            if (!saved) revokeRotatedSession(tokens)
            saved
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: ApiException) {
            if (refreshFailureDisposition(exception.error) == RefreshFailureDisposition.INVALID_CREDENTIALS &&
                tokenStore.clearIfRefreshTokenMatches(currentRefresh)
            ) {
                sessionExpiredEvents.emit(generation)
            }
            false
        } catch (exception: Exception) {
            false
        }
    }

    override suspend fun logout() {
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: return
        withContext(NonCancellable) {
            val tokens = tokenStore.takeSessionIfGenerationMatches(generation) ?: return@withContext
            revokeSession(tokens)
        }
    }

    private suspend fun revokeSession(tokens: SessionTokens) {
        withTimeoutOrNull(REMOTE_LOGOUT_TIMEOUT_MILLIS) {
            remote.logout(tokens.accessToken, tokens.refreshToken)
            true
        } ?: throw IOException("Session revocation timed out")
    }

    private suspend fun revokeRotatedSession(tokens: SessionTokens) {
        withContext(NonCancellable) {
            try {
                revokeSession(tokens)
            } catch (_: Exception) {
                // The server must revoke the token family if the response cannot be recovered.
            }
        }
    }

    override suspend fun clearSession() {
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: return
        withContext(NonCancellable) {
            tokenStore.takeSessionIfGenerationMatches(generation)
        }
    }

    private companion object {
        const val REMOTE_LOGOUT_TIMEOUT_MILLIS = 5_000L
    }

    private suspend fun ApiAuthResult.toDomainAndSave(): AuthResult {
        if (signupRequired) return AuthResult.SignupRequired(requireNotNull(signupToken), name, email, provider)
        tokenStore.saveSession(toSessionTokens())
        return AuthResult.Authenticated
    }

    private fun ApiAuthResult.toSessionTokens(): SessionTokens {
        val now = System.currentTimeMillis()
        return SessionTokens(
            accessToken = requireNotNull(accessToken),
            accessTokenExpiresAtEpochMillis = now + requireNotNull(expiresIn) * 1_000,
            refreshToken = requireNotNull(refreshToken),
            refreshTokenExpiresAtEpochMillis = now + requireNotNull(refreshTokenExpiresIn) * 1_000,
        )
    }
}
