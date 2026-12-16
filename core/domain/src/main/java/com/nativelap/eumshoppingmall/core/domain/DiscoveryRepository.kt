package com.nativelap.eumshoppingmall.core.domain

import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrandDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryEvent
import com.nativelap.eumshoppingmall.core.model.DiscoveryEventDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryFacets
import com.nativelap.eumshoppingmall.core.model.DiscoveryHome
import com.nativelap.eumshoppingmall.core.model.DiscoveryPage
import com.nativelap.eumshoppingmall.core.model.DiscoveryPopup
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.core.model.DiscoveryProductSuggestion

interface DiscoveryRepository {
    suspend fun getHome(): DiscoveryHome
    suspend fun getPopups(): List<DiscoveryPopup>
    suspend fun getCategories(): List<DiscoveryCategory>
    suspend fun getFeaturedBrands(): List<DiscoveryBrand>
    suspend fun getBrands(): List<DiscoveryBrand>
    suspend fun getBrand(brandId: Long): DiscoveryBrandDetail
    suspend fun getProducts(query: ProductQuery): DiscoveryPage<DiscoveryProduct>
    suspend fun getProductFacets(categoryId: Long?, query: String?): DiscoveryFacets
    suspend fun getProductSuggestions(query: String): List<DiscoveryProductSuggestion>
    suspend fun getRecommendedProducts(limit: Int = 10): List<DiscoveryProduct>
    suspend fun getRecommendedKeywords(): List<String>
    suspend fun getEvents(): List<DiscoveryEvent>
    suspend fun getEvent(eventId: Long): DiscoveryEventDetail
}

data class ProductQuery(
    val categoryId: Long? = null,
    val query: String? = null,
    val brands: List<String> = emptyList(),
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val certified: Boolean? = null,
    val certifications: List<String> = emptyList(),
    val excludeSoldOut: Boolean? = null,
    val sort: ProductSort = ProductSort.Recommended,
    val collection: String? = null,
    val page: Int = 0,
    val size: Int = 24,
)

enum class ProductSort(val apiValue: String) {
    Recommended("recommended"),
    Newest("newest"),
    PriceAscending("price_asc"),
    PriceDescending("price_desc"),
    Popular("popular"),
}

class DiscoveryFailure(val httpStatus: Int?, val code: String?, override val message: String?) : Exception(message)
