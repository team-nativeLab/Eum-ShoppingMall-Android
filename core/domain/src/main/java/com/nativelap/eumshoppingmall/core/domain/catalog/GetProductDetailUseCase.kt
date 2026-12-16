package com.nativelap.eumshoppingmall.core.domain.catalog

import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery

class GetProductDetailUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(productId: Long) = repository.getProductDetail(productId)
}

class GetRelatedProductsUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(productId: Long) = repository.getRelatedProducts(productId)
}

class GetProductsUseCase(private val repository: CatalogRepository) {
    // 화면 목록에서 서버 검색·필터 조건을 전달해 상품 페이지를 조회한다.
    suspend operator fun invoke(query: ProductQuery) = repository.getProducts(query)
}

class GetShippingPolicyUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke() = repository.getShippingPolicy()
}

class GetShippingLegalDocumentUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke() = repository.getShippingLegalDocument()
}
