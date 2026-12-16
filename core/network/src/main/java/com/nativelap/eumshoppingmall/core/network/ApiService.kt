package com.nativelap.eumshoppingmall.core.network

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
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    @GET("api/v1/app/config")
    suspend fun getAppConfig(): Response<ApiEnvelope<ApiAppConfig>>

    @POST("api/v1/app/auth/login")
    suspend fun login(@Body request: ApiLoginRequest): Response<ApiEnvelope<ApiTokenPair>>

    @POST("api/v1/app/auth/social/{provider}/login")
    suspend fun socialLogin(
        @Path("provider") provider: String,
        @Body request: ApiSocialLoginRequest,
    ): Response<ApiEnvelope<ApiSocialLoginResponse>>

    @POST("api/v1/app/auth/social/signup")
    suspend fun completeSocialSignup(@Body request: ApiSocialSignupRequest): Response<ApiEnvelope<ApiTokenPair>>

    @POST("api/v1/app/auth/refresh")
    suspend fun refresh(@Body request: ApiRefreshRequest): Response<ApiEnvelope<ApiTokenPair>>

    @POST("api/v1/app/auth/logout")
    suspend fun logout(@Body request: ApiRefreshRequest): Response<ApiEnvelope<String?>>

    @POST("api/v1/auth/email-verifications")
    suspend fun requestEmailVerification(@Body request: ApiEmailRequest): Response<ApiEnvelope<ApiExpirationResponse>>

    @POST("api/v1/auth/email-verifications/confirm")
    suspend fun confirmEmailVerification(@Body request: ApiEmailCodeRequest): Response<ApiEnvelope<ApiEmailVerificationResponse>>

    @POST("api/v1/auth/signup")
    suspend fun signup(@Body request: ApiSignupRequest): Response<ApiEnvelope<ApiSignupResponse>>

    @POST("api/v1/auth/find-email")
    suspend fun findEmail(@Body request: ApiFindEmailRequest): Response<ApiEnvelope<String?>>

    @POST("api/v1/auth/password-reset")
    suspend fun requestPasswordReset(@Body request: ApiEmailRequest): Response<ApiEnvelope<String?>>

    @POST("api/v1/auth/password-reset/confirm")
    suspend fun confirmPasswordReset(@Body request: ApiPasswordResetConfirmRequest): Response<ApiEnvelope<String?>>

    @GET("api/v1/legal-documents/{type}")
    suspend fun getLegalDocument(@Path("type") type: String): Response<ApiEnvelope<ApiLegalDocument>>

    @PUT("api/v1/me/marketing-consent")
    suspend fun updateMarketingConsent(@Body request: ApiMarketingConsentRequest): Response<ApiEnvelope<ApiMarketingConsentResponse>>
}
