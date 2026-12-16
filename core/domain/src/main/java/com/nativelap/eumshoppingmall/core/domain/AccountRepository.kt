package com.nativelap.eumshoppingmall.core.domain

import com.nativelap.eumshoppingmall.core.model.BusinessProfile
import com.nativelap.eumshoppingmall.core.model.CouponOffer
import com.nativelap.eumshoppingmall.core.model.MemberAddress
import com.nativelap.eumshoppingmall.core.model.MemberCoupon
import com.nativelap.eumshoppingmall.core.model.MemberMarketingConsent
import com.nativelap.eumshoppingmall.core.model.MemberPoints
import com.nativelap.eumshoppingmall.core.model.MemberProfile
import com.nativelap.eumshoppingmall.core.model.SocialAccount
import com.nativelap.eumshoppingmall.core.model.WithdrawalCheck

interface AccountRepository {
    suspend fun getProfile(): MemberProfile
    suspend fun updateName(name: String): MemberProfile
    suspend fun updatePassword(currentPassword: String, newPassword: String)
    suspend fun setMarketingConsent(agreed: Boolean): MemberMarketingConsent
    suspend fun getSocialAccounts(): List<SocialAccount>
    suspend fun linkSocial(provider: String, token: String): List<SocialAccount>
    suspend fun unlinkSocial(provider: String)
    suspend fun updateBusiness(registrationNumber: String, companyName: String, representative: String): BusinessProfile
    suspend fun deleteBusiness()
    suspend fun getAddresses(): List<MemberAddress>
    suspend fun createAddress(address: AddressInput): MemberAddress
    suspend fun updateAddress(id: Long, address: AddressInput): MemberAddress
    suspend fun deleteAddress(id: Long)
    suspend fun getCoupons(): List<MemberCoupon>
    suspend fun getCouponOffers(): List<CouponOffer>
    suspend fun downloadCoupon(id: Long): MemberCoupon
    suspend fun redeemCoupon(code: String): MemberCoupon
    suspend fun getPoints(page: Int = 0, size: Int = 20): MemberPoints
    suspend fun getWithdrawalCheck(): WithdrawalCheck
    suspend fun withdraw(request: WithdrawalInput)
}

data class AddressInput(
    val label: String,
    val recipient: String,
    val recipientPhone: String,
    val zipCode: String,
    val address: String,
    val addressDetail: String?,
    val isDefault: Boolean,
)
data class WithdrawalInput(val password: String?, val reason: String?, val reasonDetail: String?)

interface AppAuthRepository {
    suspend fun login(email: String, password: CharArray): AuthResult
    suspend fun socialLogin(provider: String, providerToken: String): AuthResult
    suspend fun completeSocialSignup(signupToken: String, name: String, phone: String, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean): AuthResult
    suspend fun refreshSession(expectedGeneration: Long? = null): Boolean
    suspend fun logout()
    suspend fun clearSession()
}

sealed interface AuthResult {
    data object Authenticated : AuthResult
    data class SignupRequired(val signupToken: String, val name: String?, val email: String?, val provider: String?) : AuthResult
}
