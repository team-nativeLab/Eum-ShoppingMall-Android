package com.nativelap.eumshoppingmall.core.domain

class GetMemberProfileUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getProfile()
}
class UpdateMemberNameUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(name: String) = repository.updateName(name)
}
class UpdateMemberPasswordUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(current: String, new: String) = repository.updatePassword(current, new)
}
class SetMarketingConsentUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(agreed: Boolean) = repository.setMarketingConsent(agreed)
}
class GetSocialAccountsUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getSocialAccounts()
}
class LinkSocialAccountUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(provider: String, token: String) = repository.linkSocial(provider, token)
}
class UnlinkSocialAccountUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(provider: String) = repository.unlinkSocial(provider)
}
class SaveBusinessProfileUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(number: String, company: String, representative: String) = repository.updateBusiness(number, company, representative)
}
class DeleteBusinessProfileUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.deleteBusiness()
}
class GetMemberAddressesUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getAddresses()
}
class SaveMemberAddressUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(address: AddressInput, id: Long? = null) = if (id == null) repository.createAddress(address) else repository.updateAddress(id, address)
}
class DeleteMemberAddressUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteAddress(id)
}
class GetMemberCouponsUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getCoupons()
}
class GetCouponOffersUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getCouponOffers()
}
class DownloadCouponUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(id: Long) = repository.downloadCoupon(id)
}
class RedeemCouponUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(code: String) = repository.redeemCoupon(code)
}
class GetMemberPointsUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(page: Int = 0, size: Int = 20) = repository.getPoints(page, size)
}
class GetWithdrawalCheckUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.getWithdrawalCheck()
}
class WithdrawMemberUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(input: WithdrawalInput) = repository.withdraw(input)
}
