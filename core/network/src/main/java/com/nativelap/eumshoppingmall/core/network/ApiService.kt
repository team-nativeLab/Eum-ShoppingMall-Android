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
import retrofit2.http.Query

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

    @GET("api/v1/home")
    suspend fun getHome(): Response<ApiEnvelope<ApiHome>>

    @GET("api/v1/popups")
    suspend fun getPopups(): Response<ApiEnvelope<List<ApiPopup>>>

    @GET("api/v1/categories")
    suspend fun getCategories(): Response<ApiEnvelope<List<ApiCategory>>>

    @GET("api/v1/brands/featured")
    suspend fun getFeaturedBrands(): Response<ApiEnvelope<List<ApiBrand>>>

    @GET("api/v1/brands")
    suspend fun getBrands(): Response<ApiEnvelope<List<ApiBrand>>>

    @GET("api/v1/brands/{brandId}")
    suspend fun getBrand(@Path("brandId") brandId: Long): Response<ApiEnvelope<ApiBrandDetail>>

    @GET("api/v1/products")
    suspend fun getProducts(
        @Query("categoryId") categoryId: Long? = null,
        @Query("query") query: String? = null,
        @Query("brand") brands: List<String> = emptyList(),
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("certified") certified: Boolean? = null,
        @Query("certification") certifications: List<String> = emptyList(),
        @Query("excludeSoldOut") excludeSoldOut: Boolean? = null,
        @Query("sort") sort: String? = null,
        @Query("collection") collection: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 24,
    ): Response<ApiEnvelope<ApiPage<ApiProduct>>>

    @GET("api/v1/products/facets")
    suspend fun getProductFacets(@Query("categoryId") categoryId: Long?, @Query("query") query: String?): Response<ApiEnvelope<ApiProductFacets>>

    @GET("api/v1/products/suggestions")
    suspend fun getProductSuggestions(@Query("query") query: String): Response<ApiEnvelope<List<ApiProductSuggestion>>>

    @GET("api/v1/products/recommended")
    suspend fun getRecommendedProducts(@Query("limit") limit: Int): Response<ApiEnvelope<List<ApiProduct>>>

    @GET("api/v1/search/recommended-keywords")
    suspend fun getRecommendedKeywords(): Response<ApiEnvelope<List<String>>>

    @GET("api/v1/events")
    suspend fun getEvents(): Response<ApiEnvelope<List<ApiEvent>>>

    @GET("api/v1/events/{eventId}")
    suspend fun getEvent(@Path("eventId") eventId: Long): Response<ApiEnvelope<ApiEventDetail>>
}
