package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.model.BusinessProfile
import com.nativelap.eumshoppingmall.core.model.BusinessStatus
import com.nativelap.eumshoppingmall.core.model.CouponDiscountType
import com.nativelap.eumshoppingmall.core.model.CouponIssueMethod
import com.nativelap.eumshoppingmall.core.model.CouponMemberTarget
import com.nativelap.eumshoppingmall.core.model.CouponOffer
import com.nativelap.eumshoppingmall.core.model.CouponStatus
import com.nativelap.eumshoppingmall.core.model.CouponTargetType
import com.nativelap.eumshoppingmall.core.model.CouponType
import com.nativelap.eumshoppingmall.core.model.MemberAddress
import com.nativelap.eumshoppingmall.core.model.MemberCoupon
import com.nativelap.eumshoppingmall.core.model.MemberMarketingConsent
import com.nativelap.eumshoppingmall.core.model.MemberPoints
import com.nativelap.eumshoppingmall.core.model.MemberProfile
import com.nativelap.eumshoppingmall.core.model.PointHistory
import com.nativelap.eumshoppingmall.core.model.SocialAccount
import com.nativelap.eumshoppingmall.core.model.WithdrawalCheck
import com.nativelap.eumshoppingmall.core.network.ApiAddress
import com.nativelap.eumshoppingmall.core.network.ApiBusinessProfile
import com.nativelap.eumshoppingmall.core.network.ApiCoupon
import com.nativelap.eumshoppingmall.core.network.ApiCouponOffer
import com.nativelap.eumshoppingmall.core.network.ApiMarketingConsentResponse
import com.nativelap.eumshoppingmall.core.network.ApiMe
import com.nativelap.eumshoppingmall.core.network.ApiPointHistory
import com.nativelap.eumshoppingmall.core.network.ApiPoints
import com.nativelap.eumshoppingmall.core.network.ApiSocialAccount
import com.nativelap.eumshoppingmall.core.network.ApiWithdrawalCheck

fun ApiMe.toDomain() = MemberProfile(
    id = requireNotNull(id), email = requireNotNull(email), name = requireNotNull(name), phone = phone,
    role = requireNotNull(role), hasPassword = requireNotNull(hasPassword), joinedAt = requireNotNull(joinedAt),
    marketingAgreed = requireNotNull(marketingAgreed), pointBalance = requireNotNull(pointBalance), business = business?.toDomain(),
)
fun ApiMarketingConsentResponse.toDomain() = MemberMarketingConsent(agreed, changedAt)

fun ApiBusinessProfile.toDomain() = BusinessProfile(
    status = enumValueOrUnknown(status, BusinessStatus.entries.toTypedArray(), BusinessStatus.UNKNOWN),
    businessRegistrationNumber = businessRegistrationNumber,
    companyName = companyName,
    representative = representative,
    requestedAt = requestedAt,
    reviewedAt = reviewedAt,
    rejectReason = rejectReason,
)
fun ApiSocialAccount.toDomain() = SocialAccount(provider, email, requireNotNull(linkedAt))
fun ApiAddress.toDomain() = MemberAddress(id, label, recipient, recipientPhone, zipCode, address, addressDetail, isDefault)
fun ApiCoupon.toDomain() = MemberCoupon(
    id, couponId, name,
    enumValueOrUnknown(discountType, CouponDiscountType.entries.toTypedArray(), CouponDiscountType.UNKNOWN),
    discountValue, maxDiscountAmount, minOrderAmount, issuedAt, expiresAt,
    enumValueOrUnknown(status, CouponStatus.entries.toTypedArray(), CouponStatus.UNKNOWN), usedAt, notice,
    enumValueOrUnknown(couponType, CouponType.entries.toTypedArray(), CouponType.UNKNOWN),
    enumValueOrUnknown(targetType, CouponTargetType.entries.toTypedArray(), CouponTargetType.UNKNOWN),
    enumValueOrUnknown(memberTarget, CouponMemberTarget.entries.toTypedArray(), CouponMemberTarget.UNKNOWN), productIds, categoryIds,
)
fun ApiCouponOffer.toDomain() = CouponOffer(
    id, name,
    enumValueOrUnknown(discountType, CouponDiscountType.entries.toTypedArray(), CouponDiscountType.UNKNOWN),
    discountValue, maxDiscountAmount, minOrderAmount, expiresAt,
    enumValueOrUnknown(issueMethod, CouponIssueMethod.entries.toTypedArray(), CouponIssueMethod.UNKNOWN),
    acquired, notice, enumValueOrUnknown(couponType, CouponType.entries.toTypedArray(), CouponType.UNKNOWN),
    enumValueOrUnknown(targetType, CouponTargetType.entries.toTypedArray(), CouponTargetType.UNKNOWN),
    enumValueOrUnknown(memberTarget, CouponMemberTarget.entries.toTypedArray(), CouponMemberTarget.UNKNOWN), productIds, categoryIds,
)
fun ApiPoints.toDomain() = MemberPoints(
    balance,
    history.content.orEmpty().map(ApiPointHistory::toDomain),
    history.page,
    history.size,
    history.totalElements,
    history.totalPages,
)
fun ApiPointHistory.toDomain() = PointHistory(id, description, amount, occurredAt, expiresAt)
fun ApiWithdrawalCheck.toDomain() = WithdrawalCheck(withdrawable, activeOrderCount, passwordRequired)

private fun <T : Enum<T>> enumValueOrUnknown(value: String, entries: Array<T>, unknown: T): T = entries.firstOrNull { entry -> entry.name == value } ?: unknown
