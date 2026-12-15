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
    @SerialName("page") val page: Int? = null,
    @SerialName("size") val size: Int? = null,
    @SerialName("totalElements") val totalElements: Long? = null,
    @SerialName("totalPages") val totalPages: Int? = null,
)

@Serializable
data class ApiInquiryRequest(
    val inquiryType: String,
    val title: String,
    val content: String,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    val privacyAgreed: Boolean,
)

@Serializable
data class ApiInquiry(
    val id: Long,
    val inquiryType: String,
    val title: String,
    val content: String,
    val status: String,
    val answer: String? = null,
    val createdAt: String,
)

@Serializable
data class ApiNotice(
    val id: Long,
    val title: String,
    val content: String? = null,
    val createdAt: String? = null,
    val publishedAt: String? = null,
    val pinned: Boolean = false,
)

@Serializable
data class ApiFaq(
    val id: Long,
    val category: String? = null,
    val question: String,
    val answer: String,
)

@Serializable
data class ApiLegalDocument(
    val type: String,
    val title: String? = null,
    val body: String? = null,
    val version: String? = null,
    val effectiveAt: String? = null,
)

@Serializable
data class ApiLegalDocumentVersion(val version: String, val title: String, val effectiveAt: String, val current: Boolean)

@Serializable
data class ApiCompany(
    val companyName: String? = null,
    val representative: String? = null,
    val businessRegistrationNumber: String? = null,
    val mailOrderSalesNumber: String? = null,
    val address: String? = null,
    val customerCenterPhone: String? = null,
    val customerCenterHours: String? = null,
    val quoteEmail: String? = null,
    val privacyOfficer: String? = null,
    val customerCenterTel: String? = null,
    val email: String? = null,
)

@Serializable
data class ApiFixedContent(
    val code: String,
    val title: String? = null,
    val body: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class ApiDiscountPolicy(
    val business: ApiBusinessDiscount? = null,
    val firstPurchase: ApiFirstPurchaseDiscount? = null,
    val coupon: ApiCouponPolicy? = null,
)

@Serializable
data class ApiShippingPolicy(
    val shippingFee: Long? = null,
    val freeShippingThreshold: Long? = null,
    val remoteAreaFeeEnabled: Boolean = false,
    val jejuExtraFee: Long = 0,
    val islandExtraFee: Long = 0,
    val islandZipRanges: String = "",
    val returnShippingFee: Long = 0,
    val exchangeShippingFee: Long = 0,
    val combineReturnShipping: Boolean = false,
)

@Serializable
data class ApiBusinessDiscount(
    val enabled: Boolean = false,
    val rate: Int = 0,
    val scope: String = "ALL",
    val categoryIds: List<Long> = emptyList(),
    val couponStacking: Boolean = false,
)

@Serializable
data class ApiFirstPurchaseDiscount(
    val enabled: Boolean = false,
    val benefitType: String = "RATE",
    val benefitValue: Long = 0,
    val maxDiscountAmount: Long? = null,
    val minimumOrderAmount: Long = 0,
    val couponStacking: Boolean = false,
)

@Serializable
data class ApiCouponPolicy(
    val allowProductAndOrderCoupon: Boolean = false,
    val allowCouponWithPoints: Boolean = false,
    val restoreOnCancel: Boolean = false,
    val restoreOnFullReturn: Boolean = false,
)
