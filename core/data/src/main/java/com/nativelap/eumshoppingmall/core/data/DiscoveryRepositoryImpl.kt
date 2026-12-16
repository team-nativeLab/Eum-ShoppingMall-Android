package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.DiscoveryFailure
import com.nativelap.eumshoppingmall.core.domain.DiscoveryRepository
import com.nativelap.eumshoppingmall.core.domain.ProductQuery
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
import com.nativelap.eumshoppingmall.core.network.ApiException

class DiscoveryRepositoryImpl(private val remoteDataSource: DiscoveryRemoteDataSource) : DiscoveryRepository {
    override suspend fun getHome() = call { remoteDataSource.getHome().toDomain() }
    override suspend fun getPopups() = call { remoteDataSource.getPopups().map { it.toDomain() } }
    override suspend fun getCategories() = call { remoteDataSource.getCategories().map { it.toDomain() } }
    override suspend fun getFeaturedBrands() = call { remoteDataSource.getFeaturedBrands().map { it.toDomain() } }
    override suspend fun getBrands() = call { remoteDataSource.getBrands().map { it.toDomain() } }
    override suspend fun getBrand(brandId: Long) = call { remoteDataSource.getBrand(brandId).toDomain() }
    override suspend fun getProducts(query: ProductQuery) = call {
        remoteDataSource.getProducts(
            query.categoryId, query.query, query.brands, query.minPrice, query.maxPrice, query.certified,
            query.certifications, query.excludeSoldOut, query.sort.apiValue, query.collection, query.page, query.size,
        ).toDomain { it.toDiscoveryProduct() }
    }
    override suspend fun getProductFacets(categoryId: Long?, query: String?) = call { remoteDataSource.getProductFacets(categoryId, query).toDomain() }
    override suspend fun getProductSuggestions(query: String) = call { remoteDataSource.getProductSuggestions(query).map { it.toDomain() } }
    override suspend fun getRecommendedProducts(limit: Int) = call { remoteDataSource.getRecommendedProducts(limit.coerceIn(1, 20)).map { it.toDomain() } }
    override suspend fun getRecommendedKeywords() = call { remoteDataSource.getRecommendedKeywords() }
    override suspend fun getEvents() = call { remoteDataSource.getEvents().map { it.toDomain() } }
    override suspend fun getEvent(eventId: Long) = call { remoteDataSource.getEvent(eventId).toDomain() }

    private suspend fun <T> call(request: suspend () -> T): T = try {
        request()
    } catch (exception: ApiException) {
        throw DiscoveryFailure(exception.error.httpStatus, exception.error.code, exception.error.message)
    }
}
