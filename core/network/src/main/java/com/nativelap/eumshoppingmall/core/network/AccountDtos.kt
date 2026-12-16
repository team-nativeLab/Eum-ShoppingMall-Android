package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class ApiMe(
    @SerialName("id") val id: Long? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("role") val role: String? = null,
    @SerialName("hasPassword") val hasPassword: Boolean? = null,
    @SerialName("joinedAt") val joinedAt: String? = null,
    @SerialName("marketingAgreed") val marketingAgreed: Boolean? = null,
    @SerialName("pointBalance") val pointBalance: Long? = null,
    @SerialName("business") val business: ApiBusinessProfile? = null,
)

@Serializable data class ApiProfileUpdateRequest(@SerialName("name") val name: String)

@Serializable data class ApiPasswordChangeRequest(@SerialName("currentPassword") val currentPassword: String, @SerialName("newPassword") val newPassword: String)

@Serializable data class ApiMarketingConsentRequest(@SerialName("agreed") val agreed: Boolean)

@Serializable data class ApiMarketingConsentResponse(@SerialName("agreed") val agreed: Boolean, @SerialName("changedAt") val changedAt: String)

@Serializable data class ApiSocialAccount(@SerialName("provider") val provider: String, @SerialName("email") val email: String? = null, @SerialName("linkedAt") val linkedAt: String? = null)

@Serializable data class ApiSocialLinkRequest(@SerialName("token") val token: String)

@Serializable data class ApiBusinessRequest(@SerialName("businessRegistrationNumber") val businessRegistrationNumber: String, @SerialName("companyName") val companyName: String, @SerialName("representative") val representative: String)

@Serializable data class ApiBusinessProfile(
    @SerialName("status") val status: String,
    @SerialName("businessRegistrationNumber") val businessRegistrationNumber: String,
    @SerialName("companyName") val companyName: String,
    @SerialName("representative") val representative: String,
    @SerialName("requestedAt") val requestedAt: String? = null,
    @SerialName("reviewedAt") val reviewedAt: String? = null,
    @SerialName("rejectReason") val rejectReason: String? = null,
)

@Serializable data class ApiAddressRequest(
    @SerialName("label") val label: String,
    @SerialName("recipient") val recipient: String,
    @SerialName("recipientPhone") val recipientPhone: String,
    @SerialName("zipCode") val zipCode: String,
    @SerialName("address") val address: String,
    @SerialName("addressDetail") val addressDetail: String? = null,
    @SerialName("isDefault") val isDefault: Boolean? = null,
)

@Serializable data class ApiAddress(
    @SerialName("id") val id: Long,
    @SerialName("label") val label: String,
    @SerialName("recipient") val recipient: String,
    @SerialName("recipientPhone") val recipientPhone: String,
    @SerialName("zipCode") val zipCode: String,
    @SerialName("address") val address: String,
    @SerialName("addressDetail") val addressDetail: String? = null,
    @SerialName("isDefault") val isDefault: Boolean,
)

@Serializable data class ApiCoupon(
    @SerialName("id") val id: Long,
    @SerialName("couponId") val couponId: Long,
    @SerialName("name") val name: String,
    @SerialName("discountType") val discountType: String,
    @SerialName("discountValue") val discountValue: Long,
    @SerialName("maxDiscountAmount") val maxDiscountAmount: Long? = null,
    @SerialName("minOrderAmount") val minOrderAmount: Long,
    @SerialName("issuedAt") val issuedAt: String,
    @SerialName("expiresAt") val expiresAt: String,
    @SerialName("status") val status: String,
    @SerialName("usedAt") val usedAt: String? = null,
    @SerialName("notice") val notice: String = "",
    @SerialName("couponType") val couponType: String,
    @SerialName("targetType") val targetType: String,
    @SerialName("memberTarget") val memberTarget: String,
    @SerialName("productIds") val productIds: List<Long> = emptyList(),
    @SerialName("categoryIds") val categoryIds: List<Long> = emptyList(),
)

@Serializable data class ApiCouponOffer(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("discountType") val discountType: String,
    @SerialName("discountValue") val discountValue: Long,
    @SerialName("maxDiscountAmount") val maxDiscountAmount: Long? = null,
    @SerialName("minOrderAmount") val minOrderAmount: Long,
    @SerialName("expiresAt") val expiresAt: String,
    @SerialName("issueMethod") val issueMethod: String,
    @SerialName("acquired") val acquired: Boolean,
    @SerialName("notice") val notice: String = "",
    @SerialName("couponType") val couponType: String,
    @SerialName("targetType") val targetType: String,
    @SerialName("memberTarget") val memberTarget: String,
    @SerialName("productIds") val productIds: List<Long> = emptyList(),
    @SerialName("categoryIds") val categoryIds: List<Long> = emptyList(),
)

@Serializable data class ApiCouponRedeemRequest(@SerialName("code") val code: String)

@Serializable data class ApiPoints(@SerialName("balance") val balance: Long, @SerialName("history") val history: ApiPage<ApiPointHistory>)

@Serializable data class ApiPointHistory(@SerialName("id") val id: Long, @SerialName("description") val description: String, @SerialName("amount") val amount: Long, @SerialName("occurredAt") val occurredAt: String, @SerialName("expiresAt") val expiresAt: String? = null)

@Serializable data class ApiWithdrawalCheck(@SerialName("withdrawable") val withdrawable: Boolean, @SerialName("activeOrderCount") val activeOrderCount: Long, @SerialName("passwordRequired") val passwordRequired: Boolean)

@Serializable data class ApiWithdrawalRequest(@SerialName("password") val password: String? = null, @SerialName("reason") val reason: String? = null, @SerialName("reasonDetail") val reasonDetail: String? = null)

@Serializable data class ApiLoginRequest(@SerialName("email") val email: String, @SerialName("password") val password: String, @SerialName("captchaToken") val captchaToken: String? = null)

@Serializable data class ApiRefreshRequest(@SerialName("refreshToken") val refreshToken: String)

@Serializable data class ApiProviderTokenRequest(@SerialName("token") val token: String)

@Serializable data class ApiSocialSignupRequest(
    @SerialName("signupToken") val signupToken: String,
    @SerialName("name") val name: String,
    @SerialName("phone") val phone: String,
    @SerialName("termsAgreed") val termsAgreed: Boolean,
    @SerialName("privacyAgreed") val privacyAgreed: Boolean,
    @SerialName("marketingAgreed") val marketingAgreed: Boolean,
)

@Serializable data class ApiAuthResult(
    @SerialName("signupRequired") val signupRequired: Boolean = false,
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("expiresIn") val expiresIn: Long? = null,
    @SerialName("refreshToken") val refreshToken: String? = null,
    @SerialName("refreshTokenExpiresIn") val refreshTokenExpiresIn: Long? = null,
    @SerialName("signupToken") val signupToken: String? = null,
    @SerialName("signupTokenExpiresIn") val signupTokenExpiresIn: Long? = null,
    @SerialName("provider") val provider: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("name") val name: String? = null,
)
