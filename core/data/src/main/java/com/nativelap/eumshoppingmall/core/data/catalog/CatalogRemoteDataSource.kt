package com.nativelap.eumshoppingmall.core.data.catalog

import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiLegalDocument
import com.nativelap.eumshoppingmall.core.network.ApiPage
import com.nativelap.eumshoppingmall.core.network.ApiProductDetail
import com.nativelap.eumshoppingmall.core.network.ApiProductSummary
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.ApiShippingPolicy

interface CatalogRemoteDataSource {
    suspend fun getProductDetail(productId: Long): ApiProductDetail
    suspend fun getRelatedProducts(productId: Long): List<ApiProductSummary>
    suspend fun getProducts(query: ProductQuery): ApiPage<ApiProductSummary>
    suspend fun getShippingPolicy(): ApiShippingPolicy
    suspend fun getShippingLegalDocument(): ApiLegalDocument
}

class CatalogRemoteDataSourceImpl(
    private val apiService: ApiService,
    private val apiExecutor: ApiExecutor,
) : CatalogRemoteDataSource {
    override suspend fun getProductDetail(productId: Long): ApiProductDetail = apiExecutor.execute { apiService.getProductDetail(productId) }

    override suspend fun getRelatedProducts(productId: Long) = apiExecutor.execute { apiService.getRelatedProducts(productId) }

    override suspend fun getProducts(query: ProductQuery) = apiExecutor.execute {
        apiService.getProducts(
            categoryId = query.categoryId,
            query = query.query,
            brands = query.brand,
            minPrice = query.minPrice,
            maxPrice = query.maxPrice,
            certified = query.certified,
            certifications = query.certifications,
            excludeSoldOut = query.excludeSoldOut,
            sort = query.sort,
            collection = query.collection,
            page = query.page,
            size = query.size,
        )
    }

    override suspend fun getShippingPolicy() = apiExecutor.execute { apiService.getShippingPolicy() }

    override suspend fun getShippingLegalDocument() = apiExecutor.execute { apiService.getShippingLegalDocument("shipping") }
}
