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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AppAuthRepositoryImpl(
    private val remote: AppAuthRemoteDataSource,
    private val tokenStore: SecureTokenStore,
    private val sessionExpiredEvents: SessionExpiredEventBus,
) : AppAuthRepository {
    private val sessionMutex = Mutex()

    override suspend fun login(email: String, password: CharArray): AuthResult = sessionMutex.withLock {
        remote.login(email, password.concatToString()).toDomainAndSave()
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

    override suspend fun refreshSession(): Boolean = sessionMutex.withLock {
        val currentRefresh = tokenStore.refreshToken()
        if (currentRefresh == null) {
            tokenStore.clear()
            sessionExpiredEvents.emit()
            return@withLock false
        }
        try {
            val authenticated = remote.refresh(currentRefresh).toDomainAndSave() == AuthResult.Authenticated
            if (!authenticated && tokenStore.clearIfRefreshTokenMatches(currentRefresh)) {
                sessionExpiredEvents.emit()
            }
            authenticated
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: ApiException) {
            if (refreshFailureDisposition(exception.error) == RefreshFailureDisposition.INVALID_CREDENTIALS &&
                tokenStore.clearIfRefreshTokenMatches(currentRefresh)
            ) {
                sessionExpiredEvents.emit()
            }
            false
        } catch (exception: Exception) {
            false
        }
    }

    override suspend fun logout() = sessionMutex.withLock {
        val accessToken = tokenStore.accessToken()
        val refreshToken = tokenStore.refreshToken()
        try {
            if (accessToken != null && refreshToken != null) {
                remote.logout(accessToken, refreshToken)
            }
        } finally {
            tokenStore.clear()
        }
    }

    override suspend fun clearSession() = sessionMutex.withLock { tokenStore.clear() }

    private suspend fun ApiAuthResult.toDomainAndSave(): AuthResult {
        if (signupRequired) return AuthResult.SignupRequired(requireNotNull(signupToken), name, email, provider)
        val now = System.currentTimeMillis()
        tokenStore.saveSession(
            SessionTokens(
                accessToken = requireNotNull(accessToken),
                accessTokenExpiresAtEpochMillis = now + requireNotNull(expiresIn) * 1_000,
                refreshToken = requireNotNull(refreshToken),
                refreshTokenExpiresAtEpochMillis = now + requireNotNull(refreshTokenExpiresIn) * 1_000,
            ),
        )
        return AuthResult.Authenticated
    }
}
