package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.AccountApiService
import com.nativelap.eumshoppingmall.core.network.ApiAddress
import com.nativelap.eumshoppingmall.core.network.ApiAddressRequest
import com.nativelap.eumshoppingmall.core.network.ApiBusinessProfile
import com.nativelap.eumshoppingmall.core.network.ApiBusinessRequest
import com.nativelap.eumshoppingmall.core.network.ApiCoupon
import com.nativelap.eumshoppingmall.core.network.ApiCouponOffer
import com.nativelap.eumshoppingmall.core.network.ApiCouponRedeemRequest
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiMarketingConsentRequest
import com.nativelap.eumshoppingmall.core.network.ApiMarketingConsentResponse
import com.nativelap.eumshoppingmall.core.network.ApiMe
import com.nativelap.eumshoppingmall.core.network.ApiPasswordChangeRequest
import com.nativelap.eumshoppingmall.core.network.ApiPoints
import com.nativelap.eumshoppingmall.core.network.ApiProfileUpdateRequest
import com.nativelap.eumshoppingmall.core.network.ApiSocialAccount
import com.nativelap.eumshoppingmall.core.network.ApiSocialLinkRequest
import com.nativelap.eumshoppingmall.core.network.ApiWithdrawalCheck
import com.nativelap.eumshoppingmall.core.network.ApiWithdrawalRequest
import com.nativelap.eumshoppingmall.core.network.AuthenticatedSessionTag
import kotlinx.serialization.json.JsonElement

interface AccountRemoteDataSource {
    suspend fun profile(): ApiMe
    suspend fun updateName(name: String): ApiMe
    suspend fun updatePassword(current: String, new: String)
    suspend fun marketingConsent(agreed: Boolean): ApiMarketingConsentResponse
    suspend fun socialAccounts(): List<ApiSocialAccount>
    suspend fun linkSocial(provider: String, token: String): List<ApiSocialAccount>
    suspend fun unlinkSocial(provider: String)
    suspend fun updateBusiness(body: ApiBusinessRequest): ApiBusinessProfile
    suspend fun deleteBusiness()
    suspend fun addresses(): List<ApiAddress>
    suspend fun createAddress(body: ApiAddressRequest): ApiAddress
    suspend fun updateAddress(id: Long, body: ApiAddressRequest): ApiAddress
    suspend fun deleteAddress(id: Long)
    suspend fun coupons(): List<ApiCoupon>
    suspend fun offers(): List<ApiCouponOffer>
    suspend fun downloadCoupon(id: Long): ApiCoupon
    suspend fun redeemCoupon(code: String): ApiCoupon
    suspend fun points(page: Int, size: Int): ApiPoints
    suspend fun withdrawalCheck(): ApiWithdrawalCheck
    suspend fun withdraw(body: ApiWithdrawalRequest, generation: Long)
}

class AccountRemoteDataSourceImpl(
    private val service: AccountApiService,
    private val executor: ApiExecutor,
) : AccountRemoteDataSource {
    override suspend fun profile() = executor.execute { service.getMe() }
    override suspend fun updateName(name: String) = executor.execute { service.updateMe(ApiProfileUpdateRequest(name)) }
    override suspend fun updatePassword(current: String, new: String) {
        executor.executeVoid { service.updatePassword(ApiPasswordChangeRequest(current, new)) }
    }
    override suspend fun marketingConsent(agreed: Boolean) = executor.execute { service.updateMarketingConsent(ApiMarketingConsentRequest(agreed)) }
    override suspend fun socialAccounts() = executor.execute { service.getSocialAccounts() }
    override suspend fun linkSocial(provider: String, token: String) = executor.execute { service.linkSocialAccount(provider, ApiSocialLinkRequest(token)) }
    override suspend fun unlinkSocial(provider: String) {
        executor.executeVoid { service.unlinkSocialAccount(provider) }
    }
    override suspend fun updateBusiness(body: ApiBusinessRequest) = executor.execute { service.updateBusiness(body) }
    override suspend fun deleteBusiness() {
        executor.executeVoid { service.deleteBusiness() }
    }
    override suspend fun addresses() = executor.execute { service.getAddresses() }
    override suspend fun createAddress(body: ApiAddressRequest) = executor.execute { service.createAddress(body) }
    override suspend fun updateAddress(id: Long, body: ApiAddressRequest) = executor.execute { service.updateAddress(id, body) }
    override suspend fun deleteAddress(id: Long) {
        executor.executeVoid { service.deleteAddress(id) }
    }
    override suspend fun coupons() = executor.execute { service.getCoupons() }
    override suspend fun offers() = executor.execute { service.getCouponOffers() }
    override suspend fun downloadCoupon(id: Long) = executor.execute { service.downloadCoupon(id) }
    override suspend fun redeemCoupon(code: String) = executor.execute { service.redeemCoupon(ApiCouponRedeemRequest(code)) }
    override suspend fun points(page: Int, size: Int) = executor.execute { service.getPoints(page, size) }
    override suspend fun withdrawalCheck() = executor.execute { service.getWithdrawalCheck() }
    override suspend fun withdraw(body: ApiWithdrawalRequest, generation: Long) {
        executor.executeVoid { service.withdraw(body, AuthenticatedSessionTag(generation)) }
    }
}
