package com.nativelap.eumshoppingmall.core.data.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
import com.nativelap.eumshoppingmall.core.domain.auth.AuthFailure
import com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository
import com.nativelap.eumshoppingmall.core.domain.auth.LegalDocument
import com.nativelap.eumshoppingmall.core.domain.auth.LegalDocumentType
import com.nativelap.eumshoppingmall.core.domain.auth.MarketingConsent
import com.nativelap.eumshoppingmall.core.domain.auth.SignupResult
import com.nativelap.eumshoppingmall.core.domain.auth.SocialLoginResult
import com.nativelap.eumshoppingmall.core.domain.auth.SocialProvider
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailCodeRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiFindEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiMarketingConsentRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiPasswordResetConfirmRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class AuthRepositoryImpl(
    private val remote: AuthRemoteDataSource,
    private val sessionCoordinator: TokenRefreshCoordinator,
    private val logoutRevokeTimeoutMillis: Long = LOGOUT_REVOKE_TIMEOUT_MILLIS,
) : AuthRepository {
    override suspend fun login(email: String, password: String) {
        val tokens = remote.login(ApiLoginRequest(email, password))
        sessionCoordinator.saveTokens(tokens)
    }

    override suspend fun socialLogin(provider: SocialProvider, token: String): SocialLoginResult {
        val response = remote.socialLogin(provider.wireValue, ApiSocialLoginRequest(token))
        if (response.signupRequired) {
            val signupToken = response.signupToken ?: throw invalidResponse()
            return SocialLoginResult.SignupRequired(signupToken, provider, response.email, response.name)
        }
        val tokens = response.toApiTokenPair()
        sessionCoordinator.saveTokens(tokens)
        return SocialLoginResult.SignedIn
    }

    override suspend fun completeSocialSignup(
        signupToken: String,
        name: String,
        phone: String?,
        termsAgreed: Boolean,
        privacyAgreed: Boolean,
        marketingAgreed: Boolean?,
    ) {
        val tokens = remote.completeSocialSignup(
            ApiSocialSignupRequest(signupToken, name, phone, termsAgreed, privacyAgreed, marketingAgreed),
        )
        sessionCoordinator.saveTokens(tokens)
    }

    override suspend fun requestEmailVerification(email: String) = remote.requestEmailVerification(ApiEmailRequest(email)).expiresAt
    override suspend fun confirmEmailVerification(email: String, code: String) = remote.confirmEmailVerification(ApiEmailCodeRequest(email, code)).verificationToken

    override suspend fun signup(
        email: String,
        name: String,
        password: String,
        phone: String?,
        verificationToken: String?,
        termsAgreed: Boolean,
        privacyAgreed: Boolean,
        marketingAgreed: Boolean?,
    ): SignupResult {
        val result = remote.signup(ApiSignupRequest(email, name, password, phone, verificationToken, termsAgreed, privacyAgreed, marketingAgreed))
        return SignupResult(result.email, result.name)
    }

    override suspend fun findEmail(name: String, phone: String) = remote.findEmail(ApiFindEmailRequest(name, phone))
    override suspend fun requestPasswordReset(email: String) = remote.requestPasswordReset(ApiEmailRequest(email))
    override suspend fun confirmPasswordReset(email: String, code: String, newPassword: String) = remote.confirmPasswordReset(ApiPasswordResetConfirmRequest(email, code, newPassword))

    override suspend fun getLegalDocument(type: LegalDocumentType): LegalDocument = remote.legalDocument(type.wireValue).let {
        LegalDocument(it.type, it.version, it.title, it.effectiveAt, it.body)
    }

    override suspend fun updateMarketingConsent(agreed: Boolean): MarketingConsent = remote.updateMarketingConsent(ApiMarketingConsentRequest(agreed)).let {
        MarketingConsent(it.agreed, it.changedAt)
    }

    override suspend fun logout() = withContext(NonCancellable) {
        sessionCoordinator.logoutWithAccess { accessToken, refreshToken ->
            if (accessToken != null) {
                withTimeout(logoutRevokeTimeoutMillis) {
                    remote.logout(ApiRefreshRequest(refreshToken), accessToken)
                }
            }
        }
    }

    override suspend fun restoreSession(): Boolean = sessionCoordinator.restoreSession()
}

private fun ApiSocialLoginResponse.toApiTokenPair() = ApiTokenPair(
    accessToken ?: throw invalidResponse(),
    expiresIn ?: throw invalidResponse(),
    refreshToken ?: throw invalidResponse(),
    refreshTokenExpiresIn ?: throw invalidResponse(),
)
private fun invalidResponse() = AuthFailure(null, AuthError.InvalidResponse)

private const val LOGOUT_REVOKE_TIMEOUT_MILLIS = 10_000L
