package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class ApiMe(
    val id: Long? = null,
    val email: String? = null,
    val name: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val hasPassword: Boolean? = null,
    val joinedAt: String? = null,
    val marketingAgreed: Boolean? = null,
    val pointBalance: Long? = null,
    val business: ApiBusinessProfile? = null,
)

@Serializable data class ApiProfileUpdateRequest(val name: String)

@Serializable data class ApiPasswordChangeRequest(val currentPassword: String, val newPassword: String)

@Serializable data class ApiMarketingConsentRequest(val agreed: Boolean)

@Serializable data class ApiMarketingConsentResponse(val agreed: Boolean, val changedAt: String)

@Serializable data class ApiSocialAccount(val provider: String, val email: String? = null, val linkedAt: String? = null)

@Serializable data class ApiSocialLinkRequest(val token: String)

@Serializable data class ApiBusinessRequest(val businessRegistrationNumber: String, val companyName: String, val representative: String)

@Serializable data class ApiBusinessProfile(
    val status: String,
    val businessRegistrationNumber: String,
    val companyName: String,
    val representative: String,
    val requestedAt: String? = null,
    val reviewedAt: String? = null,
    val rejectReason: String? = null,
)

@Serializable data class ApiAddressRequest(
    val label: String,
    val recipient: String,
    val recipientPhone: String,
    val zipCode: String,
    val address: String,
    val addressDetail: String? = null,
    val isDefault: Boolean? = null,
)

@Serializable data class ApiAddress(
    val id: Long,
    val label: String,
    val recipient: String,
    val recipientPhone: String,
    val zipCode: String,
    val address: String,
    val addressDetail: String? = null,
    val isDefault: Boolean,
)

@Serializable data class ApiCoupon(
    val id: Long,
    val couponId: Long,
    val name: String,
    val discountType: String,
    val discountValue: Long,
    val maxDiscountAmount: Long? = null,
    val minOrderAmount: Long,
    val issuedAt: String,
    val expiresAt: String,
    val status: String,
    val usedAt: String? = null,
    val notice: String = "",
    val couponType: String,
    val targetType: String,
    val memberTarget: String,
    val productIds: List<Long> = emptyList(),
    val categoryIds: List<Long> = emptyList(),
)

@Serializable data class ApiCouponOffer(
    val id: Long,
    val name: String,
    val discountType: String,
    val discountValue: Long,
    val maxDiscountAmount: Long? = null,
    val minOrderAmount: Long,
    val expiresAt: String,
    val issueMethod: String,
    val acquired: Boolean,
    val notice: String = "",
    val couponType: String,
    val targetType: String,
    val memberTarget: String,
    val productIds: List<Long> = emptyList(),
    val categoryIds: List<Long> = emptyList(),
)

@Serializable data class ApiCouponRedeemRequest(val code: String)

@Serializable data class ApiPoints(val balance: Long, val history: ApiPage<ApiPointHistory>)

@Serializable data class ApiPointHistory(val id: Long, val description: String, val amount: Long, val occurredAt: String, val expiresAt: String? = null)

@Serializable data class ApiWithdrawalCheck(val withdrawable: Boolean, val activeOrderCount: Long, val passwordRequired: Boolean)

@Serializable data class ApiWithdrawalRequest(val password: String? = null, val reason: String? = null, val reasonDetail: String? = null)

@Serializable data class ApiLoginRequest(val email: String, val password: String, val captchaToken: String? = null)

@Serializable data class ApiRefreshRequest(val refreshToken: String)

@Serializable data class ApiProviderTokenRequest(val token: String)

@Serializable data class ApiSocialSignupRequest(
    val signupToken: String,
    val name: String,
    val phone: String,
    val termsAgreed: Boolean,
    val privacyAgreed: Boolean,
    val marketingAgreed: Boolean,
)

@Serializable data class ApiAuthResult(
    val signupRequired: Boolean = false,
    val accessToken: String? = null,
    val expiresIn: Long? = null,
    val refreshToken: String? = null,
    val refreshTokenExpiresIn: Long? = null,
    val signupToken: String? = null,
    val signupTokenExpiresIn: Long? = null,
    val provider: String? = null,
    val email: String? = null,
    val name: String? = null,
)
