package com.nativelap.eumshoppingmall.core.model.catalog

data class ProductDetail(
    val id: Long,
    val name: String,
    val description: String?,
    val price: Long?,
    val listPrice: Long?,
    val priceVisible: Boolean,
    val status: String,
    val soldOut: Boolean,
    val rating: Double?,
    val reviewCount: Long,
    val shippingFeeType: String?,
    val shippingFee: Long?,
    val freeShippingThreshold: Long?,
    val images: List<ProductImage>,
    val skus: List<ProductSku>,
    val brand: String? = null,
    val imageUrl: String? = null,
    val shippingEstimate: String? = null,
    val specifications: List<ProductSpecification> = emptyList(),
)

data class ProductImage(val url: String, val alt: String = "")

data class ProductSpecification(val label: String, val value: String)

data class ProductSku(val id: Long, val optionName: String, val price: Long?, val soldOut: Boolean)
data class ProductSummary(
    val id: Long,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val price: Long?,
    val listPrice: Long?,
    val priceVisible: Boolean,
    val status: String,
    val soldOut: Boolean,
    val rating: Double?,
    val reviewCount: Int,
    val categoryId: Long? = null,
    val certifications: List<ProductCertification> = emptyList(),
    val optionRequired: Boolean = false,
    val defaultSkuId: Long? = null,
    val featured: Boolean = false,
    val todayDeal: Boolean = false,
)

data class ProductCertification(val code: String, val label: String)

data class ProductQuery(
    val query: String? = null,
    val collection: String? = null,
    val categoryId: Long? = null,
    val brand: List<String>? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val certified: Boolean? = null,
    val certifications: List<String>? = null,
    val excludeSoldOut: Boolean? = null,
    val sort: String? = null,
    val page: Int = 0,
    val size: Int = 24,
)

data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
) {
    val hasNext: Boolean get() = page + 1 < totalPages
}
data class ShippingPolicy(
    val shippingFee: Long,
    val freeShippingThreshold: Long?,
    val remoteAreaFeeEnabled: Boolean,
    val jejuExtraFee: Long,
    val islandExtraFee: Long,
    val islandZipRanges: String,
    val returnShippingFee: Long,
    val exchangeShippingFee: Long,
    val combineReturnShipping: Boolean,
)
data class LegalDocument(val title: String, val body: String)
