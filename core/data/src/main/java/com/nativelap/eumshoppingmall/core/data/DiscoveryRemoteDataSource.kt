package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiBrand
import com.nativelap.eumshoppingmall.core.network.ApiBrandDetail
import com.nativelap.eumshoppingmall.core.network.ApiCategory
import com.nativelap.eumshoppingmall.core.network.ApiEvent
import com.nativelap.eumshoppingmall.core.network.ApiEventDetail
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiHome
import com.nativelap.eumshoppingmall.core.network.ApiPage
import com.nativelap.eumshoppingmall.core.network.ApiPopup
import com.nativelap.eumshoppingmall.core.network.ApiProduct
import com.nativelap.eumshoppingmall.core.network.ApiProductFacets
import com.nativelap.eumshoppingmall.core.network.ApiProductSuggestion
import com.nativelap.eumshoppingmall.core.network.ApiProductSummary
import com.nativelap.eumshoppingmall.core.network.ApiService

interface DiscoveryRemoteDataSource {
    suspend fun getHome(): ApiHome
    suspend fun getPopups(): List<ApiPopup>
    suspend fun getCategories(): List<ApiCategory>
    suspend fun getFeaturedBrands(): List<ApiBrand>
    suspend fun getBrands(): List<ApiBrand>
    suspend fun getBrand(brandId: Long): ApiBrandDetail
    suspend fun getProducts(
        categoryId: Long?,
        query: String?,
        brands: List<String>,
        minPrice: Long?,
        maxPrice: Long?,
        certified: Boolean?,
        certifications: List<String>,
        excludeSoldOut: Boolean?,
        sort: String,
        collection: String?,
        page: Int,
        size: Int,
    ): ApiPage<ApiProductSummary>
    suspend fun getProductFacets(categoryId: Long?, query: String?): ApiProductFacets
    suspend fun getProductSuggestions(query: String): List<ApiProductSuggestion>
    suspend fun getRecommendedProducts(limit: Int): List<ApiProduct>
    suspend fun getRecommendedKeywords(): List<String>
    suspend fun getEvents(): List<ApiEvent>
    suspend fun getEvent(eventId: Long): ApiEventDetail
}

class DiscoveryRemoteDataSourceImpl(private val apiService: ApiService, private val apiExecutor: ApiExecutor) : DiscoveryRemoteDataSource {
    override suspend fun getHome() = apiExecutor.execute { apiService.getHome() }
    override suspend fun getPopups() = apiExecutor.execute { apiService.getPopups() }
    override suspend fun getCategories() = apiExecutor.execute { apiService.getCategories() }
    override suspend fun getFeaturedBrands() = apiExecutor.execute { apiService.getFeaturedBrands() }
    override suspend fun getBrands() = apiExecutor.execute { apiService.getBrands() }
    override suspend fun getBrand(brandId: Long) = apiExecutor.execute { apiService.getBrand(brandId) }
    override suspend fun getProducts(
        categoryId: Long?,
        query: String?,
        brands: List<String>,
        minPrice: Long?,
        maxPrice: Long?,
        certified: Boolean?,
        certifications: List<String>,
        excludeSoldOut: Boolean?,
        sort: String,
        collection: String?,
        page: Int,
        size: Int,
    ) = apiExecutor.execute {
        apiService.getProducts(categoryId, query, brands, minPrice, maxPrice, certified, certifications, excludeSoldOut, sort, collection, page, size)
    }
    override suspend fun getProductFacets(categoryId: Long?, query: String?) = apiExecutor.execute { apiService.getProductFacets(categoryId, query) }
    override suspend fun getProductSuggestions(query: String) = apiExecutor.execute { apiService.getProductSuggestions(query) }
    override suspend fun getRecommendedProducts(limit: Int) = apiExecutor.execute { apiService.getRecommendedProducts(limit) }
    override suspend fun getRecommendedKeywords() = apiExecutor.execute { apiService.getRecommendedKeywords() }
    override suspend fun getEvents() = apiExecutor.execute { apiService.getEvents() }
    override suspend fun getEvent(eventId: Long) = apiExecutor.execute { apiService.getEvent(eventId) }
}
