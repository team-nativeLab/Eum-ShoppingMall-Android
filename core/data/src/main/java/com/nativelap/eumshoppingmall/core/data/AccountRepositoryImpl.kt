package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AccountRepository
import com.nativelap.eumshoppingmall.core.domain.AddressInput
import com.nativelap.eumshoppingmall.core.domain.WithdrawalInput
import com.nativelap.eumshoppingmall.core.model.BusinessProfile
import com.nativelap.eumshoppingmall.core.model.CouponOffer
import com.nativelap.eumshoppingmall.core.model.MemberAddress
import com.nativelap.eumshoppingmall.core.model.MemberCoupon
import com.nativelap.eumshoppingmall.core.model.MemberPoints
import com.nativelap.eumshoppingmall.core.model.MemberProfile
import com.nativelap.eumshoppingmall.core.model.SocialAccount
import com.nativelap.eumshoppingmall.core.model.WithdrawalCheck
import com.nativelap.eumshoppingmall.core.network.ApiAddressRequest
import com.nativelap.eumshoppingmall.core.network.ApiBusinessRequest
import com.nativelap.eumshoppingmall.core.network.ApiWithdrawalRequest
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

class AccountRepositoryImpl(
    private val remote: AccountRemoteDataSource,
    private val tokenStore: SecureTokenStore,
    private val coordinator: com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator,
) : AccountRepository {
    override suspend fun getProfile() = remote.profile().toDomain()
    override suspend fun updateName(name: String) = remote.updateName(name).toDomain()
    override suspend fun updatePassword(currentPassword: String, newPassword: String) = remote.updatePassword(currentPassword, newPassword)
    override suspend fun setMarketingConsent(agreed: Boolean) = remote.marketingConsent(agreed).toDomain()
    override suspend fun getSocialAccounts() = remote.socialAccounts().map { it.toDomain() }
    override suspend fun linkSocial(provider: String, token: String) = remote.linkSocial(provider, token).map { it.toDomain() }
    override suspend fun unlinkSocial(provider: String) = remote.unlinkSocial(provider)
    override suspend fun updateBusiness(registrationNumber: String, companyName: String, representative: String) = remote.updateBusiness(ApiBusinessRequest(registrationNumber, companyName, representative)).toDomain()
    override suspend fun deleteBusiness() = remote.deleteBusiness()
    override suspend fun getAddresses() = remote.addresses().map { it.toDomain() }
    override suspend fun createAddress(address: AddressInput) = remote.createAddress(address.toRequest()).toDomain()
    override suspend fun updateAddress(id: Long, address: AddressInput) = remote.updateAddress(id, address.toRequest()).toDomain()
    override suspend fun deleteAddress(id: Long) = remote.deleteAddress(id)
    override suspend fun getCoupons() = remote.coupons().map { it.toDomain() }
    override suspend fun getCouponOffers() = remote.offers().map { it.toDomain() }
    override suspend fun downloadCoupon(id: Long) = remote.downloadCoupon(id).toDomain()
    override suspend fun redeemCoupon(code: String) = remote.redeemCoupon(code).toDomain()
    override suspend fun getPoints(page: Int, size: Int) = remote.points(page, size).toDomain()
    override suspend fun getWithdrawalCheck() = remote.withdrawalCheck().toDomain()
    override suspend fun withdraw(request: WithdrawalInput) {
        withdrawAndClearSession(
            tokenStore,
            withdraw = { generation -> remote.withdraw(ApiWithdrawalRequest(request.password, request.reason, request.reasonDetail), generation) },
            clear = coordinator::expireSessionIfGenerationMatches,
        )
    }

    private fun AddressInput.toRequest() = ApiAddressRequest(label, recipient, recipientPhone, zipCode, address, addressDetail, isDefault)
}

internal suspend fun withdrawAndClearSession(
    tokenStore: SecureTokenStore,
    clear: suspend (Long) -> Unit = {
        tokenStore.takeSessionIfGenerationMatches(it)
        Unit
    },
    withdraw: suspend (Long) -> Unit,
) {
    val generation = tokenStore.accessTokenSnapshot()?.generation ?: throw IOException("Session is unavailable")
    withContext(NonCancellable) {
        val completed = withTimeoutOrNull(30_000L) {
            withdraw(generation)
            true
        }
        if (completed == null) throw IOException("Withdrawal confirmation timed out")
        clear(generation)
    }
}
