package com.nativelap.eumshoppingmall.core.domain.catalog

import com.nativelap.eumshoppingmall.core.model.catalog.LegalDocument
import com.nativelap.eumshoppingmall.core.model.catalog.PagedResult
import com.nativelap.eumshoppingmall.core.model.catalog.ProductDetail
import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import com.nativelap.eumshoppingmall.core.model.catalog.ShippingPolicy

interface CatalogRepository {
    suspend fun getProductDetail(productId: Long): ProductDetail
    suspend fun getRelatedProducts(productId: Long): List<ProductSummary>
    suspend fun getProducts(query: ProductQuery): PagedResult<ProductSummary>
    suspend fun getShippingPolicy(): ShippingPolicy
    suspend fun getShippingLegalDocument(): LegalDocument?
}
