package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.model.DiscoveryBanner
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrandDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrandFacet
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategoryFacet
import com.nativelap.eumshoppingmall.core.model.DiscoveryCertificationFacet
import com.nativelap.eumshoppingmall.core.model.DiscoveryEvent
import com.nativelap.eumshoppingmall.core.model.DiscoveryEventDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryFacets
import com.nativelap.eumshoppingmall.core.model.DiscoveryHome
import com.nativelap.eumshoppingmall.core.model.DiscoveryPage
import com.nativelap.eumshoppingmall.core.model.DiscoveryPopup
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.core.model.DiscoveryProductSuggestion
import com.nativelap.eumshoppingmall.core.network.ApiPage

internal fun com.nativelap.eumshoppingmall.core.network.ApiCategory.toDomain() = DiscoveryCategory(id, parentId, name, slug, description, iconKey)

internal fun com.nativelap.eumshoppingmall.core.network.ApiProduct.toDomain() = DiscoveryProduct(
    id, name, price, listPrice, priceVisible, status, soldOut, optionRequired, defaultSkuId,
    imageUrl, rating, reviewCount, categoryId, null, brandName, certifications.map { it.code },
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiProductSummary.toDiscoveryProduct() = DiscoveryProduct(
    id = id,
    name = name,
    price = price,
    listPrice = listPrice,
    priceVisible = priceVisible,
    status = status,
    soldOut = soldOut,
    optionRequired = optionRequired,
    defaultSkuId = defaultSkuId,
    imageUrl = imageUrl,
    rating = rating,
    reviewCount = reviewCount,
    categoryId = categoryId,
    brandId = null,
    brandName = brand,
    certifications = certifications.map { certification -> certification.code },
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiBrand.toDomain() = DiscoveryBrand(id, name, englishName, logoUrl, productCount)

internal fun com.nativelap.eumshoppingmall.core.network.ApiEvent.toDomain() = DiscoveryEvent(id, title, subtitle, startAt, endAt, status, eyebrow, heroTitle, heroDescription, body, searchKeyword)

internal fun com.nativelap.eumshoppingmall.core.network.ApiPopup.toDomain() = DiscoveryPopup(id, title, imageUrl, body)

internal fun com.nativelap.eumshoppingmall.core.network.ApiHome.toDomain() = DiscoveryHome(
    banners = banners.map { DiscoveryBanner(it.title, it.description, it.imageUrl, it.slot) },
    heroSlides = heroSlides.map { com.nativelap.eumshoppingmall.core.model.DiscoveryHeroSlide(it.eyebrow, it.title, it.description, it.tagline, it.imageUrl, it.destination, it.ctaLabel, it.secondaryCta) },
    promoBanners = promoBanners.map { com.nativelap.eumshoppingmall.core.model.DiscoveryPromoBanner(it.title, it.description, it.imageUrl, it.tone, it.destination) },
    serviceBenefits = serviceBenefits.map { com.nativelap.eumshoppingmall.core.model.DiscoveryServiceBenefit(it.title, it.description, it.imageUrl) },
    newProducts = newProducts.map { it.toDomain() },
    featuredProducts = featuredProducts.map { it.toDomain() },
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiBrandDetail.toDomain() = DiscoveryBrandDetail(
    DiscoveryBrand(id, name, englishName, logoUrl, productCount),
    tagline,
    coverImageUrl,
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiEventDetail.toDomain() = DiscoveryEventDetail(
    DiscoveryEvent(id, title, subtitle, startAt, endAt, status, eyebrow, heroTitle, heroDescription, body, searchKeyword),
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiProductFacets.toDomain() = DiscoveryFacets(
    totalCount ?: 0L,
    keywordTotalCount ?: 0L,
    categories.map { DiscoveryCategoryFacet(it.value, it.label, it.count) },
    brands.map { DiscoveryBrandFacet(it.value, it.label, it.count) },
    certifications.map { DiscoveryCertificationFacet(it.value, it.label, it.count) },
)

internal fun com.nativelap.eumshoppingmall.core.network.ApiProductSuggestion.toDomain() = DiscoveryProductSuggestion(id, name, null)

internal fun <T : Any, R> ApiPage<T>.toDomain(mapper: (T) -> R) = DiscoveryPage(
    content.orEmpty().map(mapper),
    page ?: 0,
    size ?: 24,
    totalElements ?: 0L,
    totalPages ?: 0,
)
