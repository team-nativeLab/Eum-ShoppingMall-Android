package com.nativelap.eumshoppingmall.core.network

import retrofit2.Response
import retrofit2.http.GET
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
}
