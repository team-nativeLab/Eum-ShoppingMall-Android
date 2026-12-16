package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    @SerialName("success") val success: Boolean? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: T? = null,
    @SerialName("errors") val errors: List<ApiFieldError>? = null,
    @SerialName("timestamp") val timestamp: String? = null,
)

@Serializable
data class ApiFieldError(
    @SerialName("field") val field: String? = null,
    @SerialName("reason") val reason: String? = null,
)

@Serializable
data class ApiAppConfig(
    @SerialName("minVersion") val minVersion: String? = null,
    @SerialName("latestVersion") val latestVersion: String? = null,
    @SerialName("maintenance") val maintenance: Boolean? = null,
    @SerialName("maintenanceMessage") val maintenanceMessage: String? = null,
)

@Serializable
data class ApiPage<T>(
    @SerialName("content") val content: List<T>? = null,
    @SerialName("page") val page: Int,
    @SerialName("size") val size: Int,
    @SerialName("totalElements") val totalElements: Long,
    @SerialName("totalPages") val totalPages: Int,
)

@Serializable
data class ApiInquiryRequest(
    @SerialName("inquiryType") val inquiryType: String,
    @SerialName("title") val title: String,
    @SerialName("content") val content: String,
    @SerialName("contactPhone") val contactPhone: String? = null,
    @SerialName("contactEmail") val contactEmail: String? = null,
    @SerialName("privacyAgreed") val privacyAgreed: Boolean,
)

@Serializable
data class ApiInquiry(
    @SerialName("id") val id: Long,
    @SerialName("inquiryType") val inquiryType: String,
    @SerialName("title") val title: String,
    @SerialName("content") val content: String,
    @SerialName("status") val status: String,
    @SerialName("answer") val answer: String? = null,
    @SerialName("createdAt") val createdAt: String,
)

@Serializable
data class ApiNotice(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String,
    @SerialName("content") val content: String? = null,
    @SerialName("createdAt") val createdAt: String? = null,
    @SerialName("publishedAt") val publishedAt: String? = null,
    @SerialName("pinned") val pinned: Boolean = false,
)

@Serializable
data class ApiFaq(
    @SerialName("id") val id: Long,
    @SerialName("category") val category: String? = null,
    @SerialName("question") val question: String,
    @SerialName("answer") val answer: String,
)

@Serializable
data class ApiLegalDocument(
    @SerialName("type") val type: String,
    @SerialName("title") val title: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("version") val version: String? = null,
    @SerialName("effectiveAt") val effectiveAt: String? = null,
)

@Serializable
data class ApiLegalDocumentVersion(@SerialName("version") val version: String, @SerialName("title") val title: String, @SerialName("effectiveAt") val effectiveAt: String, @SerialName("current") val current: Boolean)

@Serializable
data class ApiCompany(
    @SerialName("companyName") val companyName: String? = null,
    @SerialName("representative") val representative: String? = null,
    @SerialName("businessRegistrationNumber") val businessRegistrationNumber: String? = null,
    @SerialName("mailOrderSalesNumber") val mailOrderSalesNumber: String? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("customerCenterPhone") val customerCenterPhone: String? = null,
    @SerialName("customerCenterHours") val customerCenterHours: String? = null,
    @SerialName("quoteEmail") val quoteEmail: String? = null,
    @SerialName("privacyOfficer") val privacyOfficer: String? = null,
    @SerialName("customerCenterTel") val customerCenterTel: String? = null,
    @SerialName("email") val email: String? = null,
)

@Serializable
data class ApiFixedContent(
    @SerialName("code") val code: String,
    @SerialName("title") val title: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null,
)

@Serializable
data class ApiDiscountPolicy(
    @SerialName("business") val business: ApiBusinessDiscount? = null,
    @SerialName("firstPurchase") val firstPurchase: ApiFirstPurchaseDiscount? = null,
    @SerialName("coupon") val coupon: ApiCouponPolicy? = null,
)

@Serializable
data class ApiShippingPolicy(
    @SerialName("shippingFee") val shippingFee: Long? = null,
    @SerialName("freeShippingThreshold") val freeShippingThreshold: Long? = null,
    @SerialName("remoteAreaFeeEnabled") val remoteAreaFeeEnabled: Boolean = false,
    @SerialName("jejuExtraFee") val jejuExtraFee: Long = 0,
    @SerialName("islandExtraFee") val islandExtraFee: Long = 0,
    @SerialName("islandZipRanges") val islandZipRanges: String = "",
    @SerialName("returnShippingFee") val returnShippingFee: Long = 0,
    @SerialName("exchangeShippingFee") val exchangeShippingFee: Long = 0,
    @SerialName("combineReturnShipping") val combineReturnShipping: Boolean = false,
)

@Serializable
data class ApiBusinessDiscount(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("rate") val rate: Int = 0,
    @SerialName("scope") val scope: String = "ALL",
    @SerialName("categoryIds") val categoryIds: List<Long> = emptyList(),
    @SerialName("couponStacking") val couponStacking: Boolean = false,
)

@Serializable
data class ApiFirstPurchaseDiscount(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("benefitType") val benefitType: String = "RATE",
    @SerialName("benefitValue") val benefitValue: Long = 0,
    @SerialName("maxDiscountAmount") val maxDiscountAmount: Long? = null,
    @SerialName("minimumOrderAmount") val minimumOrderAmount: Long = 0,
    @SerialName("couponStacking") val couponStacking: Boolean = false,
)

@Serializable
data class ApiCouponPolicy(
    @SerialName("allowProductAndOrderCoupon") val allowProductAndOrderCoupon: Boolean = false,
    @SerialName("allowCouponWithPoints") val allowCouponWithPoints: Boolean = false,
    @SerialName("restoreOnCancel") val restoreOnCancel: Boolean = false,
    @SerialName("restoreOnFullReturn") val restoreOnFullReturn: Boolean = false,
)

@Serializable
data class ApiAppTokens(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("expiresIn") val expiresIn: Long,
    @SerialName("refreshToken") val refreshToken: String,
    @SerialName("refreshTokenExpiresIn") val refreshTokenExpiresIn: Long,
)

@Serializable
data class ApiProductDetail(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("brand") val brand: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("images") val images: List<ApiProductImage> = emptyList(),
    @SerialName("price") val price: Long? = null,
    @SerialName("listPrice") val listPrice: Long? = null,
    @SerialName("priceVisible") val priceVisible: Boolean,
    @SerialName("status") val status: String,
    @SerialName("soldOut") val soldOut: Boolean,
    @SerialName("skus") val skus: List<ApiProductSku> = emptyList(),
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewCount") val reviewCount: Int,
    @SerialName("shippingEstimate") val shippingEstimate: String? = null,
    @SerialName("shippingFeeType") val shippingFeeType: String,
    @SerialName("shippingFee") val shippingFee: Long? = null,
    @SerialName("freeShippingThreshold") val freeShippingThreshold: Long? = null,
    @SerialName("specifications") val specifications: List<ApiProductSpecification> = emptyList(),
)

@Serializable
data class ApiProductImage(@SerialName("url") val url: String, @SerialName("alt") val alt: String)

@Serializable
data class ApiProductSku(
    @SerialName("id") val id: Long,
    @SerialName("optionName") val optionName: String,
    @SerialName("price") val price: Long? = null,
    @SerialName("soldOut") val soldOut: Boolean,
)

@Serializable
data class ApiProductSpecification(
    @SerialName("label") val label: String,
    @SerialName("value") val value: String,
)

@Serializable
data class ApiProductSummary(
    @SerialName("id") val id: Long,
    @SerialName("categoryId") val categoryId: Long? = null,
    @SerialName("name") val name: String,
    @SerialName("brand") val brand: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("price") val price: Long? = null,
    @SerialName("listPrice") val listPrice: Long? = null,
    @SerialName("priceVisible") val priceVisible: Boolean,
    @SerialName("status") val status: String,
    @SerialName("soldOut") val soldOut: Boolean,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewCount") val reviewCount: Int,
    @SerialName("certifications") val certifications: List<ApiProductCertification> = emptyList(),
    @SerialName("optionRequired") val optionRequired: Boolean = false,
    @SerialName("defaultSkuId") val defaultSkuId: Long? = null,
    @SerialName("featured") val featured: Boolean = false,
    @SerialName("todayDeal") val todayDeal: Boolean = false,
)

@Serializable
data class ApiProductCertification(
    @SerialName("code") val code: String,
    @SerialName("label") val label: String,
)

@Serializable
data class ApiProductReviewSummary(
    @SerialName("productId") val productId: Long,
    @SerialName("averageRating") val averageRating: Double? = null,
    @SerialName("totalCount") val totalCount: Int,
    @SerialName("ratingCounts") val ratingCounts: Map<String, Int> = emptyMap(),
    @SerialName("photoReviewCount") val photoReviewCount: Int,
)

@Serializable
data class ApiProductReview(
    @SerialName("id") val id: Long,
    @SerialName("authorName") val authorName: String,
    @SerialName("rating") val rating: Int,
    @SerialName("content") val content: String,
    @SerialName("optionLabel") val optionLabel: String,
    @SerialName("createdAt") val createdAt: String,
    @SerialName("adminReply") val adminReply: String? = null,
    @SerialName("adminRepliedAt") val adminRepliedAt: String? = null,
    @SerialName("isMine") val isMine: Boolean,
    @SerialName("images") val images: List<ApiReviewImage> = emptyList(),
)

@Serializable
data class ApiReviewImage(@SerialName("url") val url: String)

@Serializable
data class ApiCreateReviewRequest(
    @SerialName("orderItemId") val orderItemId: Long,
    @SerialName("rating") val rating: Int,
    @SerialName("content") val content: String,
    @SerialName("imageKeys") val imageKeys: List<String> = emptyList(),
)

@Serializable
data class ApiUpdateReviewRequest(
    @SerialName("rating") val rating: Int? = null,
    @SerialName("content") val content: String? = null,
)

@Serializable
data class ApiReviewReportRequest(
    @SerialName("reason") val reason: String,
    @SerialName("detail") val detail: String? = null,
)

@Serializable
data class ApiReviewReport(
    @SerialName("id") val id: Long,
    @SerialName("reviewId") val reviewId: Long,
    @SerialName("reason") val reason: String,
    @SerialName("detail") val detail: String? = null,
    @SerialName("status") val status: String,
    @SerialName("createdAt") val createdAt: String,
)

@Serializable
data class ApiReviewableItem(
    @SerialName("orderItemId") val orderItemId: Long,
    @SerialName("orderNo") val orderNo: String,
    @SerialName("orderedAt") val orderedAt: String,
    @SerialName("productId") val productId: Long,
    @SerialName("productName") val productName: String,
    @SerialName("optionLabel") val optionLabel: String,
    @SerialName("imageUrl") val imageUrl: String? = null,
)

@Serializable
data class ApiCustomerUpload(
    @SerialName("fileKey") val fileKey: String,
    @SerialName("purpose") val purpose: String,
    @SerialName("url") val url: String,
    @SerialName("urlExpiresAt") val urlExpiresAt: String? = null,
)

@Serializable
data class ApiProductQuestion(
    @SerialName("id") val id: Long,
    @SerialName("authorName") val authorName: String,
    @SerialName("title") val title: String,
    @SerialName("content") val content: String? = null,
    @SerialName("isPrivate") val isPrivate: Boolean,
    @SerialName("status") val status: String,
    @SerialName("createdAt") val createdAt: String,
    @SerialName("answer") val answer: String? = null,
    @SerialName("answeredAt") val answeredAt: String? = null,
    @SerialName("isMine") val isMine: Boolean,
)

@Serializable
data class ApiCreateProductQuestionRequest(
    @SerialName("title") val title: String,
    @SerialName("content") val content: String,
    @SerialName("isPrivate") val isPrivate: Boolean,
)
