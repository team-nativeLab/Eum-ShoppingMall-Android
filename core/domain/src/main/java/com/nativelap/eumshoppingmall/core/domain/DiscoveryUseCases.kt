package com.nativelap.eumshoppingmall.core.domain

/** 화면과 Repository 사이에서 discovery API 동작을 제공한다. */
class DiscoveryUseCases(private val repository: DiscoveryRepository) {
    suspend fun home() = repository.getHome()
    suspend fun popups() = repository.getPopups()
    suspend fun categories() = repository.getCategories()
    suspend fun featuredBrands() = repository.getFeaturedBrands()
    suspend fun brands() = repository.getBrands()
    suspend fun brand(brandId: Long) = repository.getBrand(brandId)
    suspend fun products(query: ProductQuery) = repository.getProducts(query)
    suspend fun facets(categoryId: Long?, query: String?) = repository.getProductFacets(categoryId, query)
    suspend fun suggestions(query: String) = repository.getProductSuggestions(query)
    suspend fun recommendedProducts(limit: Int = 10) = repository.getRecommendedProducts(limit)
    suspend fun recommendedKeywords() = repository.getRecommendedKeywords()
    suspend fun events() = repository.getEvents()
    suspend fun event(eventId: Long) = repository.getEvent(eventId)
}
