package com.nativelap.eumshoppingmall.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InquiryReceipt(val id: Long, val status: String, val createdAt: String)
data class Notice(val id: Long, val title: String, val content: String?, val createdAt: String?, val publishedAt: String?, val pinned: Boolean)
data class Faq(val id: Long, val category: String?, val question: String, val answer: String)
data class LegalDocument(val type: String, val title: String?, val content: String?, val version: String?, val effectiveAt: String?)
data class LegalDocumentVersion(val version: String, val title: String, val effectiveAt: String, val current: Boolean)
data class CompanyInfo(
    val companyName: String?,
    val representative: String?,
    val businessRegistrationNumber: String?,
    val mailOrderSalesNumber: String?,
    val address: String?,
    val email: String?,
    val quoteEmail: String?,
    val privacyOfficer: String?,
    val customerCenterPhone: String?,
    val customerCenterTel: String?,
    val customerCenterHours: String?,
)
data class FixedContent(val code: String, val title: String?, val body: String?, val updatedAt: String?)
data class DiscountPolicy(
    val business: BusinessDiscount?,
    val firstPurchase: FirstPurchaseDiscount?,
    val coupon: CouponPolicy?,
)
data class BusinessDiscount(val enabled: Boolean, val rate: Int, val scope: String, val categoryIds: List<Long>, val couponStacking: Boolean)
data class FirstPurchaseDiscount(val enabled: Boolean, val benefitType: String, val benefitValue: Long, val maxDiscountAmount: Long?, val minimumOrderAmount: Long, val couponStacking: Boolean)
data class CouponPolicy(val allowProductAndOrderCoupon: Boolean, val allowCouponWithPoints: Boolean, val restoreOnCancel: Boolean, val restoreOnFullReturn: Boolean)
data class ShippingPolicy(val shippingFee: Long?, val freeShippingThreshold: Long?, val remoteAreaFeeEnabled: Boolean, val jejuExtraFee: Long, val islandExtraFee: Long, val returnShippingFee: Long, val exchangeShippingFee: Long)

enum class ShippingPolicyLoadStatus { Loading, Available, Empty, Error }

data class ShippingPolicySnapshot(
    val shippingFeeWon: Long? = null,
    val freeShippingThresholdWon: Long? = null,
    val loadStatus: ShippingPolicyLoadStatus = ShippingPolicyLoadStatus.Loading,
)

object ShippingPolicyDefaults {
    private val mutableSnapshot = MutableStateFlow(ShippingPolicySnapshot())
    val state = mutableSnapshot.asStateFlow()

    fun publish(policy: ShippingPolicy) {
        mutableSnapshot.value = if (policy.shippingFee != null && policy.freeShippingThreshold != null) {
            ShippingPolicySnapshot(policy.shippingFee, policy.freeShippingThreshold, ShippingPolicyLoadStatus.Available)
        } else {
            ShippingPolicySnapshot(loadStatus = ShippingPolicyLoadStatus.Empty)
        }
    }

    fun markLoading() {
        mutableSnapshot.value = mutableSnapshot.value.copy(loadStatus = ShippingPolicyLoadStatus.Loading)
    }

    fun markError() {
        mutableSnapshot.value = mutableSnapshot.value.copy(loadStatus = ShippingPolicyLoadStatus.Error)
    }
}
