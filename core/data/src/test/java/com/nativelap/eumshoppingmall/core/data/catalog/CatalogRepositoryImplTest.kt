package com.nativelap.eumshoppingmall.core.data.catalog

import com.nativelap.eumshoppingmall.core.domain.catalog.CatalogFailure
import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiLegalDocument
import com.nativelap.eumshoppingmall.core.network.ApiPage
import com.nativelap.eumshoppingmall.core.network.ApiProductCertification
import com.nativelap.eumshoppingmall.core.network.ApiProductDetail
import com.nativelap.eumshoppingmall.core.network.ApiProductImage
import com.nativelap.eumshoppingmall.core.network.ApiProductSku
import com.nativelap.eumshoppingmall.core.network.ApiProductSpecification
import com.nativelap.eumshoppingmall.core.network.ApiProductSummary
import com.nativelap.eumshoppingmall.core.network.ApiShippingPolicy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CatalogRepositoryImplTest {
    @Test
    fun productPagePreservesServerFieldsAndPagination() = runBlocking {
        val remoteDataSource = FakeCatalogRemoteDataSource()
        val repository = CatalogRepositoryImpl(remoteDataSource)
        val query = ProductQuery(query = "안전모", collection = "featured", page = 1, size = 12)

        val productPage = repository.getProducts(query)

        assertEquals(query, remoteDataSource.requestedQuery)
        assertEquals(1, productPage.page)
        assertEquals(12, productPage.size)
        assertEquals(25L, productPage.totalElements)
        assertEquals(3, productPage.totalPages)
        assertEquals(true, productPage.hasNext)
        assertEquals(42L, productPage.items.single().id)
        assertEquals(false, productPage.items.single().priceVisible)
        assertEquals(8L, productPage.items.single().defaultSkuId)
        assertEquals(true, productPage.items.single().optionRequired)
        assertEquals(9L, productPage.items.single().categoryId)
        assertEquals("KCS", productPage.items.single().certifications.single().code)
    }

    @Test
    fun productPricesAndSkuFinalUnitPriceAreMappedWithoutRecalculation() = runBlocking {
        val repository = CatalogRepositoryImpl(FakeCatalogRemoteDataSource())

        val product = repository.getProductDetail(42)

        assertEquals(1200L, product.price)
        assertEquals(1500L, product.listPrice)
        assertEquals(875L, product.skus.single().price)
        assertEquals(true, product.priceVisible)
        assertEquals(false, product.soldOut)
        assertEquals("브랜드", product.brand)
        assertEquals("https://example.test/main.jpg", product.imageUrl)
        assertEquals("3일 이내 출고", product.shippingEstimate)
        assertEquals("상품 정면", product.images.single().alt)
        assertEquals("재질", product.specifications.single().label)
        assertEquals("면", product.specifications.single().value)
    }

    @Test
    fun shippingPolicyPreservesIslandZipRanges() = runBlocking {
        val policy = CatalogRepositoryImpl(FakeCatalogRemoteDataSource()).getShippingPolicy()

        assertEquals("40200-40240,23100", policy.islandZipRanges)
    }

    @Test
    fun missingShippingDocumentIsOptionalButOtherFailuresRemainVisible() {
        runBlocking {
            val remote = FakeCatalogRemoteDataSource()
            val repository = CatalogRepositoryImpl(remote)

            remote.legalDocumentFailure = ApiException(ApiError.Http(404, "NOT_FOUND", "missing", emptyList()))
            assertNull(repository.getShippingLegalDocument())

            remote.legalDocumentFailure = ApiException(ApiError.Http(503, "UNAVAILABLE", "failed", emptyList()))
            assertThrows(CatalogFailure.Unavailable::class.java) {
                runBlocking { repository.getShippingLegalDocument() }
            }
        }
    }
}

private class FakeCatalogRemoteDataSource : CatalogRemoteDataSource {
    var requestedQuery: ProductQuery? = null
    var legalDocumentFailure: ApiException? = null

    override suspend fun getProductDetail(productId: Long) = ApiProductDetail(
        id = productId,
        name = "상품",
        brand = "브랜드",
        imageUrl = "https://example.test/main.jpg",
        images = listOf(ApiProductImage("https://example.test/detail.jpg", "상품 정면")),
        price = 1200,
        listPrice = 1500,
        priceVisible = true,
        status = "ON_SALE",
        soldOut = false,
        skus = listOf(ApiProductSku(7, "옵션 A", 875, false)),
        reviewCount = 2,
        shippingFeeType = "FIXED",
        shippingEstimate = "3일 이내 출고",
        specifications = listOf(ApiProductSpecification("재질", "면")),
    )

    override suspend fun getRelatedProducts(productId: Long): List<ApiProductSummary> = emptyList()
    override suspend fun getProducts(query: ProductQuery): ApiPage<ApiProductSummary> {
        requestedQuery = query
        return ApiPage(
            content = listOf(
                ApiProductSummary(
                    id = 42,
                    categoryId = 9,
                    name = "목록 상품",
                    imageUrl = null,
                    price = null,
                    listPrice = null,
                    priceVisible = false,
                    status = "ON_SALE",
                    soldOut = false,
                    rating = null,
                    reviewCount = 0,
                    certifications = listOf(ApiProductCertification("KCS", "KCs 안전인증")),
                    optionRequired = true,
                    defaultSkuId = 8,
                    featured = true,
                    todayDeal = false,
                ),
            ),
            page = 1,
            size = 12,
            totalElements = 25,
            totalPages = 3,
        )
    }
    override suspend fun getShippingPolicy() = ApiShippingPolicy(2500, null, false, 0, 0, "40200-40240,23100", 3000, 3000, true)
    override suspend fun getShippingLegalDocument(): ApiLegalDocument {
        legalDocumentFailure?.let { throw it }
        return ApiLegalDocument("shipping", "v1", "배송 안내", "2026-01-01", "본문")
    }
}
