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
import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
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
    suspend fun logout(@Body request: ApiRefreshRequest, @Header("Authorization") authorization: String): Response<ApiEnvelope<String?>>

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

    @PUT("api/v1/me/marketing-consent")
    suspend fun updateMarketingConsent(@Body request: ApiMarketingConsentRequest): Response<ApiEnvelope<ApiMarketingConsentResponse>>

    @GET("api/v1/products/{productId}")
    suspend fun getProductDetail(@Path("productId") productId: Long): Response<ApiEnvelope<ApiProductDetail>>

    @GET("api/v1/products/{productId}/related")
    suspend fun getRelatedProducts(@Path("productId") productId: Long, @Query("limit") limit: Int = 10): Response<ApiEnvelope<List<ApiProductSummary>>>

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
        @Query("brand") brands: List<String>? = null,
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("certified") certified: Boolean? = null,
        @Query("certification") certifications: List<String>? = null,
        @Query("excludeSoldOut") excludeSoldOut: Boolean? = null,
        @Query("sort") sort: String? = null,
        @Query("collection") collection: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 24,
    ): Response<ApiEnvelope<ApiPage<ApiProductSummary>>>

    @GET("api/v1/legal-documents/{type}")
    suspend fun getShippingLegalDocument(@Path("type") type: String): Response<ApiEnvelope<com.nativelap.eumshoppingmall.core.network.ApiLegalDocument>>

    @GET("api/v1/legal-documents/{type}/versions")
    suspend fun getLegalDocumentVersions(@Path("type") type: String): Response<ApiEnvelope<List<ApiLegalDocumentVersion>>>

    @POST("api/v1/support/inquiries")
    suspend fun createInquiry(@Body request: ApiInquiryRequest): Response<ApiEnvelope<ApiInquiry>>

    @GET("api/v1/notices")
    suspend fun getNotices(@Query("page") page: Int = 0, @Query("size") size: Int = 20, @Query("sort") sort: String = "id,DESC"): Response<ApiEnvelope<ApiPage<ApiNotice>>>

    @GET("api/v1/notices/{noticeId}")
    suspend fun getNotice(@Path("noticeId") noticeId: Long): Response<ApiEnvelope<ApiNotice>>

    @GET("api/v1/faqs")
    suspend fun getFaqs(): Response<ApiEnvelope<List<ApiFaq>>>

    @GET("api/v1/company")
    suspend fun getCompany(): Response<ApiEnvelope<ApiCompany>>

    @GET("api/v1/contents/{code}")
    suspend fun getFixedContent(@Path("code") code: String): Response<ApiEnvelope<ApiFixedContent>>

    @GET("api/v1/discount-policy")
    suspend fun getDiscountPolicy(): Response<ApiEnvelope<ApiDiscountPolicy>>

    @GET("api/v1/shipping-policy")
    suspend fun getShippingPolicy(): Response<ApiEnvelope<ApiShippingPolicy>>

    @GET("api/v1/legal-documents/{type}")
    suspend fun getLegalDocument(@Path("type") type: String): Response<ApiEnvelope<com.nativelap.eumshoppingmall.core.network.ApiLegalDocument>>

    @GET("api/v1/products/{productId}/reviews/summary")
    suspend fun getReviewSummary(@Path("productId") productId: Long): Response<ApiEnvelope<ApiProductReviewSummary>>

    @GET("api/v1/products/{productId}/reviews")
    suspend fun getReviews(
        @Path("productId") productId: Long,
        @Query("sort") sort: String = "latest",
        @Query("photoOnly") photoOnly: Boolean = false,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
    ): Response<ApiEnvelope<ApiPage<ApiProductReview>>>

    @POST("api/v1/products/{productId}/reviews")
    suspend fun createReview(
        @Path("productId") productId: Long,
        @Body request: ApiCreateReviewRequest,
    ): Response<ApiEnvelope<ApiProductReview>>

    @PATCH("api/v1/products/{productId}/reviews/{reviewId}")
    suspend fun updateReview(
        @Path("productId") productId: Long,
        @Path("reviewId") reviewId: Long,
        @Body request: ApiUpdateReviewRequest,
    ): Response<ApiEnvelope<ApiProductReview>>

    @DELETE("api/v1/products/{productId}/reviews/{reviewId}")
    suspend fun deleteReview(
        @Path("productId") productId: Long,
        @Path("reviewId") reviewId: Long,
    ): Response<ApiEnvelope<JsonElement>>

    @POST("api/v1/products/{productId}/reviews/{reviewId}/reports")
    suspend fun reportReview(
        @Path("productId") productId: Long,
        @Path("reviewId") reviewId: Long,
        @Body request: ApiReviewReportRequest,
    ): Response<ApiEnvelope<ApiReviewReport>>

    @GET("api/v1/me/reviewable-items")
    suspend fun getReviewableItems(): Response<ApiEnvelope<List<ApiReviewableItem>>>

    @Multipart
    @POST("api/v1/me/uploads")
    suspend fun uploadReviewImage(
        @Query("purpose") purpose: String = "REVIEW",
        @Part file: MultipartBody.Part,
    ): Response<ApiEnvelope<ApiCustomerUpload>>

    @GET("api/v1/products/{productId}/questions")
    suspend fun getProductQuestions(
        @Path("productId") productId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
    ): Response<ApiEnvelope<ApiPage<ApiProductQuestion>>>

    @POST("api/v1/products/{productId}/questions")
    suspend fun createProductQuestion(
        @Path("productId") productId: Long,
        @Body request: ApiCreateProductQuestionRequest,
    ): Response<ApiEnvelope<ApiProductQuestion>>

    @DELETE("api/v1/products/{productId}/questions/{questionId}")
    suspend fun deleteProductQuestion(
        @Path("productId") productId: Long,
        @Path("questionId") questionId: Long,
    ): Response<ApiEnvelope<JsonElement>>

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
