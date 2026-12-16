package com.nativelap.eumshoppingmall.core.data.catalog

import com.nativelap.eumshoppingmall.core.domain.catalog.CatalogFailure
import com.nativelap.eumshoppingmall.core.domain.catalog.CatalogRepository
import com.nativelap.eumshoppingmall.core.model.catalog.LegalDocument
import com.nativelap.eumshoppingmall.core.model.catalog.PagedResult
import com.nativelap.eumshoppingmall.core.model.catalog.ProductCertification
import com.nativelap.eumshoppingmall.core.model.catalog.ProductDetail
import com.nativelap.eumshoppingmall.core.model.catalog.ProductImage
import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSku
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSpecification
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import com.nativelap.eumshoppingmall.core.model.catalog.ShippingPolicy
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiProductSummary

class CatalogRepositoryImpl(
    private val remoteDataSource: CatalogRemoteDataSource,
) : CatalogRepository {
    override suspend fun getProductDetail(productId: Long) = catalogOperation { remoteDataSource.getProductDetail(productId) }.let { response ->
        ProductDetail(
            id = response.id,
            name = response.name,
            description = response.description,
            price = response.price,
            listPrice = response.listPrice,
            priceVisible = response.priceVisible,
            status = response.status,
            soldOut = response.soldOut,
            rating = response.rating,
            reviewCount = response.reviewCount.toLong(),
            shippingFeeType = response.shippingFeeType,
            shippingFee = response.shippingFee,
            freeShippingThreshold = response.freeShippingThreshold,
            images = response.images.map { ProductImage(it.url, it.alt) },
            skus = response.skus.map { ProductSku(it.id, it.optionName, it.price, it.soldOut) },
            brand = response.brand,
            imageUrl = response.imageUrl,
            shippingEstimate = response.shippingEstimate,
            specifications = response.specifications.map { ProductSpecification(it.label, it.value) },
        )
    }

    override suspend fun getRelatedProducts(productId: Long) = catalogOperation { remoteDataSource.getRelatedProducts(productId) }.map { it.toProductSummary() }

    override suspend fun getProducts(query: ProductQuery): PagedResult<ProductSummary> = catalogOperation { remoteDataSource.getProducts(query) }.let { response ->
        PagedResult(
            items = response.content.orEmpty().map { it.toProductSummary() },
            page = response.page ?: query.page,
            size = response.size ?: query.size,
            totalElements = response.totalElements ?: 0L,
            totalPages = response.totalPages ?: 0,
        )
    }

    override suspend fun getShippingPolicy() = catalogOperation { remoteDataSource.getShippingPolicy() }.let {
        ShippingPolicy(
            it.shippingFee ?: throw CatalogFailure.Unavailable,
            it.freeShippingThreshold,
            it.remoteAreaFeeEnabled,
            it.jejuExtraFee,
            it.islandExtraFee,
            it.islandZipRanges,
            it.returnShippingFee,
            it.exchangeShippingFee,
            it.combineReturnShipping,
        )
    }

    override suspend fun getShippingLegalDocument(): LegalDocument? = try {
        catalogOperation { remoteDataSource.getShippingLegalDocument() }.let {
            val title = it.title?.takeIf(String::isNotBlank) ?: return null
            val body = it.body?.takeIf(String::isNotBlank) ?: return null
            LegalDocument(title, body)
        }
    } catch (exception: ApiException) {
        if (exception.error.httpStatus == 404) null else throw exception
    }

    private suspend fun <T> catalogOperation(block: suspend () -> T): T = try {
        block()
    } catch (exception: ApiException) {
        if (exception.error.httpStatus == 404) throw exception
        throw when {
            exception.error.httpStatus == 401 || exception.error.code == "SESSION_EXPIRED" -> CatalogFailure.Unauthorized
            exception.error is ApiError.Network -> CatalogFailure.Network
            else -> CatalogFailure.Unavailable
        }
    }

    private fun ApiProductSummary.toProductSummary() = ProductSummary(
        id = id,
        name = name,
        brand = brand,
        imageUrl = imageUrl,
        price = price,
        listPrice = listPrice,
        priceVisible = priceVisible,
        status = status,
        soldOut = soldOut,
        rating = rating,
        reviewCount = reviewCount,
        categoryId = categoryId,
        certifications = certifications.map { ProductCertification(it.code, it.label) },
        optionRequired = optionRequired,
        defaultSkuId = defaultSkuId,
        featured = featured,
        todayDeal = todayDeal,
    )
}
