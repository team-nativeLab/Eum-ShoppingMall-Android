package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppAuthRepository
import com.nativelap.eumshoppingmall.core.domain.AuthResult
import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AppAuthRepositoryImpl(
    private val remote: AppAuthRemoteDataSource,
    private val tokenStore: SecureTokenStore,
    private val sessionExpiredEvents: SessionExpiredEventBus,
    private val sessionCoordinator: TokenRefreshCoordinator,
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

    override suspend fun refreshSession(): Boolean = sessionMutex.withLock { sessionCoordinator.restoreSession() }

    override suspend fun logout() = sessionMutex.withLock {
        sessionCoordinator.logoutWithAccess { accessToken, refreshToken ->
            if (accessToken != null) remote.logout(accessToken, refreshToken)
        }
    }

    override suspend fun clearSession() = sessionMutex.withLock { sessionCoordinator.expireSession() }

    private suspend fun ApiAuthResult.toDomainAndSave(): AuthResult {
        if (signupRequired) return AuthResult.SignupRequired(requireNotNull(signupToken), name, email, provider)
        sessionCoordinator.saveTokens(
            ApiTokenPair(
                requireNotNull(accessToken),
                requireNotNull(expiresIn),
                requireNotNull(refreshToken),
                requireNotNull(refreshTokenExpiresIn),
            ),
        )
        return AuthResult.Authenticated
    }
}
