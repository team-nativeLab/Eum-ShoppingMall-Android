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
