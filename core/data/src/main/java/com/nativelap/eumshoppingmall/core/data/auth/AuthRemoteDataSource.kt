package com.nativelap.eumshoppingmall.core.data.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
import com.nativelap.eumshoppingmall.core.domain.auth.AuthFailure
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailCodeRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailVerificationResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiExpirationResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiFindEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiLegalDocument
import com.nativelap.eumshoppingmall.core.network.auth.ApiLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiMarketingConsentRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiMarketingConsentResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiPasswordResetConfirmRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSignupResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import retrofit2.Response

interface AuthRemoteDataSource {
    suspend fun login(request: ApiLoginRequest): ApiTokenPair
    suspend fun socialLogin(provider: String, request: ApiSocialLoginRequest): ApiSocialLoginResponse
    suspend fun completeSocialSignup(request: ApiSocialSignupRequest): ApiTokenPair
    suspend fun requestEmailVerification(request: ApiEmailRequest): ApiExpirationResponse
    suspend fun confirmEmailVerification(request: ApiEmailCodeRequest): ApiEmailVerificationResponse
    suspend fun signup(request: ApiSignupRequest): ApiSignupResponse
    suspend fun findEmail(request: ApiFindEmailRequest)
    suspend fun requestPasswordReset(request: ApiEmailRequest)
    suspend fun confirmPasswordReset(request: ApiPasswordResetConfirmRequest)
    suspend fun legalDocument(type: String): ApiLegalDocument
    suspend fun updateMarketingConsent(request: ApiMarketingConsentRequest): ApiMarketingConsentResponse
    suspend fun logout(request: ApiRefreshRequest, accessToken: String)
}

class AuthRemoteDataSourceImpl(
    private val service: ApiService,
    private val authenticatedService: ApiService,
    private val executor: ApiExecutor,
) : AuthRemoteDataSource {
    override suspend fun login(request: ApiLoginRequest) = executor.executeAuth { service.login(request) }
    override suspend fun socialLogin(provider: String, request: ApiSocialLoginRequest) = executor.executeAuth { service.socialLogin(provider, request) }
    override suspend fun completeSocialSignup(request: ApiSocialSignupRequest) = executor.executeAuth { service.completeSocialSignup(request) }
    override suspend fun requestEmailVerification(request: ApiEmailRequest) = executor.executeAuth { service.requestEmailVerification(request) }
    override suspend fun confirmEmailVerification(request: ApiEmailCodeRequest) = executor.executeAuth { service.confirmEmailVerification(request) }
    override suspend fun signup(request: ApiSignupRequest) = executor.executeAuth { service.signup(request) }
    override suspend fun findEmail(request: ApiFindEmailRequest) = executor.executeVoidAuth { service.findEmail(request) }
    override suspend fun requestPasswordReset(request: ApiEmailRequest) = executor.executeVoidAuth { service.requestPasswordReset(request) }
    override suspend fun confirmPasswordReset(request: ApiPasswordResetConfirmRequest) = executor.executeVoidAuth { service.confirmPasswordReset(request) }
    override suspend fun legalDocument(type: String): ApiLegalDocument {
        val document = executor.executeAuth { service.getLegalDocument(type) }
        return ApiLegalDocument(
            type = document.type,
            version = document.version ?: throw AuthFailure(null, AuthError.InvalidResponse),
            title = document.title ?: throw AuthFailure(null, AuthError.InvalidResponse),
            effectiveAt = document.effectiveAt ?: throw AuthFailure(null, AuthError.InvalidResponse),
            body = document.body ?: throw AuthFailure(null, AuthError.InvalidResponse),
        )
    }
    override suspend fun updateMarketingConsent(request: ApiMarketingConsentRequest) = executor.executeAuth { authenticatedService.updateMarketingConsent(request) }
    override suspend fun logout(request: ApiRefreshRequest, accessToken: String) = executor.executeVoidAuth { service.logout(request, "Bearer $accessToken") }
}

private suspend fun <T : Any> ApiExecutor.executeAuth(request: suspend () -> retrofit2.Response<com.nativelap.eumshoppingmall.core.network.ApiEnvelope<T>>): T = try {
    execute(request)
} catch (exception: ApiException) {
    val apiError = exception.error
    throw AuthFailure(
        apiError.httpStatus,
        apiError.toAuthError(),
        apiError.fieldErrors.map { fieldError -> fieldError.field to fieldError.reason },
        apiError.retryAfter,
    )
}

private suspend fun ApiExecutor.executeVoidAuth(request: suspend () -> retrofit2.Response<com.nativelap.eumshoppingmall.core.network.ApiEnvelope<String?>>) {
    try {
        executeVoid(request)
    } catch (exception: ApiException) {
        val apiError = exception.error
        throw AuthFailure(
            apiError.httpStatus,
            apiError.toAuthError(),
            apiError.fieldErrors.map { fieldError -> fieldError.field to fieldError.reason },
            apiError.retryAfter,
        )
    }
}

internal fun ApiError.toAuthError(): AuthError = when (this) {
    is ApiError.InvalidResponse -> AuthError.InvalidResponse
    is ApiError.Network -> AuthError.Network
    else -> code.toAuthError()
}

internal fun String?.toAuthError(): AuthError = when (this) {
    "LOGIN_FAILED" -> AuthError.LoginFailed
    "LOGIN_LOCKED" -> AuthError.LoginLocked
    "ACCOUNT_SUSPENDED" -> AuthError.AccountSuspended
    "EMAIL_ALREADY_EXISTS" -> AuthError.EmailAlreadyExists
    "CAPTCHA_REQUIRED" -> AuthError.CaptchaRequired
    "INVALID_INPUT" -> AuthError.InvalidInput
    "TOO_MANY_REQUESTS" -> AuthError.TooManyRequests
    "SERVICE_UNAVAILABLE" -> AuthError.ServiceUnavailable
    "INVALID_RESPONSE" -> AuthError.InvalidResponse
    else -> AuthError.Unknown
}
