package com.nativelap.eumshoppingmall.core.model

data class MemberProfile(
    val id: Long,
    val email: String,
    val name: String,
    val phone: String?,
    val role: String,
    val hasPassword: Boolean,
    val joinedAt: String,
    val marketingAgreed: Boolean,
    val pointBalance: Long,
    val business: BusinessProfile?,
)
data class MemberMarketingConsent(val agreed: Boolean, val changedAt: String)
data class SocialAccount(val provider: String, val email: String?, val linkedAt: String)
data class BusinessProfile(
    val status: BusinessStatus,
    val businessRegistrationNumber: String,
    val companyName: String,
    val representative: String,
    val requestedAt: String?,
    val reviewedAt: String?,
    val rejectReason: String?,
)
enum class BusinessStatus { PENDING, APPROVED, REJECTED, UNKNOWN }
data class MemberAddress(
    val id: Long,
    val label: String,
    val recipient: String,
    val recipientPhone: String,
    val zipCode: String,
    val address: String,
    val addressDetail: String?,
    val isDefault: Boolean,
)
enum class CouponStatus { AVAILABLE, PAUSED, USED, EXPIRED, UNKNOWN }
enum class CouponDiscountType { RATE, AMOUNT, UNKNOWN }
enum class CouponType { PRODUCT, ORDER, UNKNOWN }
enum class CouponTargetType { ALL, PRODUCTS, CATEGORIES, UNKNOWN }
enum class CouponMemberTarget { ALL, BUSINESS, PERSONAL, UNKNOWN }
enum class CouponIssueMethod { AUTOMATIC, DOWNLOAD, CODE, ADMIN, UNKNOWN }
data class MemberCoupon(
    val id: Long,
    val couponId: Long,
    val name: String,
    val discountType: CouponDiscountType,
    val discountValue: Long,
    val maxDiscountAmount: Long?,
    val minOrderAmount: Long,
    val issuedAt: String,
    val expiresAt: String,
    val status: CouponStatus,
    val usedAt: String?,
    val notice: String,
    val couponType: CouponType,
    val targetType: CouponTargetType,
    val memberTarget: CouponMemberTarget,
    val productIds: List<Long>,
    val categoryIds: List<Long>,
)
data class CouponOffer(
    val id: Long,
    val name: String,
    val discountType: CouponDiscountType,
    val discountValue: Long,
    val maxDiscountAmount: Long?,
    val minOrderAmount: Long,
    val expiresAt: String,
    val issueMethod: CouponIssueMethod,
    val acquired: Boolean,
    val notice: String,
    val couponType: CouponType,
    val targetType: CouponTargetType,
    val memberTarget: CouponMemberTarget,
    val productIds: List<Long>,
    val categoryIds: List<Long>,
)
data class MemberPoints(val balance: Long, val history: List<PointHistory>, val page: Int, val size: Int, val totalElements: Long, val totalPages: Int)
data class PointHistory(val id: Long, val description: String, val amount: Long, val occurredAt: String, val expiresAt: String?)
data class WithdrawalCheck(val withdrawable: Boolean, val activeOrderCount: Long, val passwordRequired: Boolean)
