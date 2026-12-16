package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiHome(
    @SerialName("banners") val banners: List<ApiHomeBanner> = emptyList(),
    @SerialName("newProducts") val newProducts: List<ApiProduct> = emptyList(),
    @SerialName("heroSlides") val heroSlides: List<ApiHeroSlide> = emptyList(),
    @SerialName("promoBanners") val promoBanners: List<ApiPromoBanner> = emptyList(),
    @SerialName("serviceBenefits") val serviceBenefits: List<ApiServiceBenefit> = emptyList(),
    @SerialName("featuredProducts") val featuredProducts: List<ApiProduct> = emptyList(),
)

@Serializable
data class ApiHomeBanner(
    @SerialName("id") val id: String? = null,
    @SerialName("slot") val slot: Int? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
)

@Serializable data class ApiHeroSlide(@SerialName("id") val id: String? = null, @SerialName("eyebrow") val eyebrow: String? = null, @SerialName("title") val title: String? = null, @SerialName("description") val description: String? = null, @SerialName("tagline") val tagline: String? = null, @SerialName("imageUrl") val imageUrl: String? = null, @SerialName("destination") val destination: String? = null, @SerialName("ctaLabel") val ctaLabel: String? = null, @SerialName("secondaryCta") val secondaryCta: String? = null)

@Serializable data class ApiPromoBanner(@SerialName("id") val id: String? = null, @SerialName("title") val title: List<String> = emptyList(), @SerialName("description") val description: String? = null, @SerialName("imageUrl") val imageUrl: String? = null, @SerialName("tone") val tone: String? = null, @SerialName("destination") val destination: String? = null)

@Serializable data class ApiServiceBenefit(@SerialName("title") val title: String? = null, @SerialName("description") val description: String? = null, @SerialName("imageUrl") val imageUrl: String? = null)

@Serializable
data class ApiPopup(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("body") val body: String? = null,
)

@Serializable
data class ApiCategory(
    @SerialName("id") val id: Long,
    @SerialName("parentId") val parentId: Long? = null,
    @SerialName("name") val name: String,
    @SerialName("slug") val slug: String,
    @SerialName("description") val description: String? = null,
    @SerialName("iconKey") val iconKey: String? = null,
)

@Serializable
data class ApiBrand(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("englishName") val englishName: String? = null,
    @SerialName("logoUrl") val logoUrl: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("productCount") val productCount: Long? = null,
    @SerialName("accentColor") val accentColor: String? = null,
)

@Serializable
data class ApiBrandDetail(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("englishName") val englishName: String? = null,
    @SerialName("logoUrl") val logoUrl: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("productCount") val productCount: Long? = null,
    @SerialName("coverImageUrl") val coverImageUrl: String? = null,
    @SerialName("mainField") val mainField: String? = null,
    @SerialName("originCountry") val originCountry: String? = null,
    @SerialName("certification") val certification: String? = null,
    @SerialName("accentColor") val accentColor: String? = null,
)

@Serializable
data class ApiProduct(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("price") val price: Long? = null,
    @SerialName("listPrice") val listPrice: Long? = null,
    @SerialName("priceVisible") val priceVisible: Boolean? = null,
    @SerialName("certifications") val certifications: List<ApiCertification> = emptyList(),
    @SerialName("status") val status: String? = null,
    @SerialName("soldOut") val soldOut: Boolean? = null,
    @SerialName("optionRequired") val optionRequired: Boolean? = null,
    @SerialName("defaultSkuId") val defaultSkuId: Long? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewCount") val reviewCount: Int? = null,
    @SerialName("categoryId") val categoryId: Long? = null,
    @SerialName("brand") val brandName: String? = null,
)

@Serializable data class ApiCertification(@SerialName("code") val code: String, @SerialName("label") val label: String)

@Serializable
data class ApiProductFacets(
    @SerialName("totalCount") val totalCount: Long? = null,
    @SerialName("keywordTotalCount") val keywordTotalCount: Long? = null,
    @SerialName("categories") val categories: List<ApiLongFacet> = emptyList(),
    @SerialName("brands") val brands: List<ApiStringFacet> = emptyList(),
    @SerialName("certifications") val certifications: List<ApiStringFacet> = emptyList(),
)

@Serializable data class ApiLongFacet(@SerialName("value") val value: Long, @SerialName("label") val label: String, @SerialName("count") val count: Long)

@Serializable data class ApiStringFacet(@SerialName("value") val value: String, @SerialName("label") val label: String, @SerialName("count") val count: Long)

@Serializable
data class ApiBrandFacet(
    @SerialName("name") val name: String,
    @SerialName("count") val count: Int? = null,
)

@Serializable
data class ApiProductSuggestion(
    @SerialName("productId") val id: Long? = null,
    @SerialName("name") val name: String,
    @SerialName("brand") val brandName: String? = null,
)

@Serializable
data class ApiEvent(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("startAt") val startAt: String? = null,
    @SerialName("endAt") val endAt: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("eyebrow") val eyebrow: String? = null,
    @SerialName("heroTitle") val heroTitle: String? = null,
    @SerialName("heroDescription") val heroDescription: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("searchKeyword") val searchKeyword: String? = null,
)

@Serializable
data class ApiEventDetail(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("startAt") val startAt: String? = null,
    @SerialName("endAt") val endAt: String? = null,
    @SerialName("eyebrow") val eyebrow: String? = null,
    @SerialName("heroTitle") val heroTitle: String? = null,
    @SerialName("heroDescription") val heroDescription: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("searchKeyword") val searchKeyword: String? = null,
)
