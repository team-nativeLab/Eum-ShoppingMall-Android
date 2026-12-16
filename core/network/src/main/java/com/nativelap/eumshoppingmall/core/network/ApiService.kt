package com.nativelap.eumshoppingmall.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("api/v1/app/config")
    suspend fun getAppConfig(): Response<ApiEnvelope<ApiAppConfig>>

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

    @POST("api/v1/support/inquiries")
    suspend fun createInquiry(@Body request: ApiInquiryRequest): Response<ApiEnvelope<ApiInquiry>>

    @GET("api/v1/notices")
    suspend fun getNotices(@Query("page") page: Int = 0, @Query("size") size: Int = 20, @Query("sort") sort: String = "id,DESC"): Response<ApiEnvelope<ApiPage<ApiNotice>>>

    @GET("api/v1/notices/{noticeId}")
    suspend fun getNotice(@Path("noticeId") noticeId: Long): Response<ApiEnvelope<ApiNotice>>

    @GET("api/v1/faqs")
    suspend fun getFaqs(): Response<ApiEnvelope<List<ApiFaq>>>

    @GET("api/v1/legal-documents/{type}")
    suspend fun getLegalDocument(@Path("type") type: String): Response<ApiEnvelope<ApiLegalDocument>>

    @GET("api/v1/legal-documents/{type}/versions")
    suspend fun getLegalDocumentVersions(@Path("type") type: String): Response<ApiEnvelope<List<ApiLegalDocumentVersion>>>

    @GET("api/v1/company")
    suspend fun getCompany(): Response<ApiEnvelope<ApiCompany>>

    @GET("api/v1/contents/{code}")
    suspend fun getFixedContent(@Path("code") code: String): Response<ApiEnvelope<ApiFixedContent>>

    @GET("api/v1/discount-policy")
    suspend fun getDiscountPolicy(): Response<ApiEnvelope<ApiDiscountPolicy>>

    @GET("api/v1/shipping-policy")
    suspend fun getShippingPolicy(): Response<ApiEnvelope<ApiShippingPolicy>>
}
