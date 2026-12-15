package com.nativelap.eumshoppingmall.core.model

enum class ProductCollection {
    All,
    Featured,
    Today,
    Discounted,
    Recommended,
}

data class DiscoveryCategory(
    val id: Long,
    val parentId: Long?,
    val name: String,
    val slug: String,
    val description: String?,
    val iconKey: String?,
)

data class DiscoveryProduct(
    val id: Long,
    val name: String,
    val price: Long?,
    val listPrice: Long?,
    val priceVisible: Boolean?,
    val status: String?,
    val soldOut: Boolean?,
    val optionRequired: Boolean?,
    val defaultSkuId: Long?,
    val imageUrl: String?,
    val rating: Double?,
    val reviewCount: Int?,
    val categoryId: Long?,
    val brandId: Long?,
    val brandName: String?,
    val certifications: List<String> = emptyList(),
)

data class DiscoveryPage<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

data class DiscoveryBrand(val id: Long, val name: String, val englishName: String?, val logoUrl: String?, val productCount: Long?)

data class DiscoveryEvent(
    val id: Long,
    val title: String,
    val subtitle: String?,
    val startAt: String?,
    val endAt: String?,
    val status: String?,
    val eyebrow: String? = null,
    val heroTitle: String? = null,
    val heroDescription: String? = null,
    val body: String? = null,
    val searchKeyword: String? = null,
)

data class DiscoveryPopup(val id: Long, val title: String, val imageUrl: String?, val body: String?)

data class DiscoveryBanner(val title: String?, val description: String?, val imageUrl: String?, val slot: Int?)

data class DiscoveryBrandDetail(val brand: DiscoveryBrand, val description: String?, val bannerUrl: String?)

data class DiscoveryEventDetail(val event: DiscoveryEvent)

data class DiscoveryFacets(
    val totalCount: Long,
    val keywordTotalCount: Long,
    val categories: List<DiscoveryCategoryFacet>,
    val brands: List<DiscoveryBrandFacet>,
    val certifications: List<DiscoveryCertificationFacet>,
)

data class DiscoveryCategoryFacet(val categoryId: Long, val label: String, val count: Long)

data class DiscoveryBrandFacet(val name: String, val label: String, val count: Long)

data class DiscoveryCertificationFacet(val value: String, val label: String, val count: Long)

data class DiscoveryProductSuggestion(val id: Long?, val name: String, val imageUrl: String?)

data class DiscoveryHome(
    val banners: List<DiscoveryBanner>,
    val heroSlides: List<DiscoveryHeroSlide> = emptyList(),
    val promoBanners: List<DiscoveryPromoBanner> = emptyList(),
    val serviceBenefits: List<DiscoveryServiceBenefit> = emptyList(),
    val newProducts: List<DiscoveryProduct> = emptyList(),
    val featuredProducts: List<DiscoveryProduct> = emptyList(),
)

data class DiscoveryHeroSlide(
    val eyebrow: String?,
    val title: String?,
    val description: String?,
    val tagline: String?,
    val imageUrl: String?,
    val destination: String?,
    val ctaLabel: String?,
    val secondaryCta: String?,
)

data class DiscoveryPromoBanner(val title: List<String>, val description: String?, val imageUrl: String?, val tone: String?, val destination: String?)

data class DiscoveryServiceBenefit(val title: String?, val description: String?, val imageUrl: String?)
