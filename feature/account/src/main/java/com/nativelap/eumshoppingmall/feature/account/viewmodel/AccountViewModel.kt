package com.nativelap.eumshoppingmall.feature.account.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.AddressInput
import com.nativelap.eumshoppingmall.core.domain.DeleteBusinessProfileUseCase
import com.nativelap.eumshoppingmall.core.domain.DeleteMemberAddressUseCase
import com.nativelap.eumshoppingmall.core.domain.DownloadCouponUseCase
import com.nativelap.eumshoppingmall.core.domain.GetCouponOffersUseCase
import com.nativelap.eumshoppingmall.core.domain.GetMemberAddressesUseCase
import com.nativelap.eumshoppingmall.core.domain.GetMemberCouponsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetMemberPointsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetMemberProfileUseCase
import com.nativelap.eumshoppingmall.core.domain.GetSocialAccountsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetWithdrawalCheckUseCase
import com.nativelap.eumshoppingmall.core.domain.LinkSocialAccountUseCase
import com.nativelap.eumshoppingmall.core.domain.RedeemCouponUseCase
import com.nativelap.eumshoppingmall.core.domain.SaveBusinessProfileUseCase
import com.nativelap.eumshoppingmall.core.domain.SaveMemberAddressUseCase
import com.nativelap.eumshoppingmall.core.domain.SetMarketingConsentUseCase
import com.nativelap.eumshoppingmall.core.domain.UnlinkSocialAccountUseCase
import com.nativelap.eumshoppingmall.core.domain.UpdateMemberNameUseCase
import com.nativelap.eumshoppingmall.core.domain.UpdateMemberPasswordUseCase
import com.nativelap.eumshoppingmall.core.domain.WithdrawMemberUseCase
import com.nativelap.eumshoppingmall.core.domain.WithdrawalInput
import com.nativelap.eumshoppingmall.core.model.BusinessProfile
import com.nativelap.eumshoppingmall.core.model.CouponOffer
import com.nativelap.eumshoppingmall.core.model.MemberAddress
import com.nativelap.eumshoppingmall.core.model.MemberCoupon
import com.nativelap.eumshoppingmall.core.model.MemberPoints
import com.nativelap.eumshoppingmall.core.model.MemberProfile
import com.nativelap.eumshoppingmall.core.model.SocialAccount
import com.nativelap.eumshoppingmall.core.model.WithdrawalCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AccountPage { PROFILE, SOCIAL, BUSINESS, ADDRESSES, COUPONS, OFFERS, POINTS, WITHDRAWAL }

data class AccountUiState(
    val page: AccountPage = AccountPage.PROFILE,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val profile: MemberProfile? = null,
    val socialAccounts: List<SocialAccount> = emptyList(),
    val business: BusinessProfile? = null,
    val addresses: List<MemberAddress> = emptyList(),
    val coupons: List<MemberCoupon> = emptyList(),
    val offers: List<CouponOffer> = emptyList(),
    val points: MemberPoints? = null,
    val withdrawal: WithdrawalCheck? = null,
    val withdrawing: Boolean = false,
)

class AccountViewModel(
    private val getProfile: GetMemberProfileUseCase,
    private val updateName: UpdateMemberNameUseCase,
    private val updatePassword: UpdateMemberPasswordUseCase,
    private val marketingConsent: SetMarketingConsentUseCase,
    private val getSocial: GetSocialAccountsUseCase,
    private val linkSocial: LinkSocialAccountUseCase,
    private val unlinkSocial: UnlinkSocialAccountUseCase,
    private val saveBusinessProfile: SaveBusinessProfileUseCase,
    private val deleteBusiness: DeleteBusinessProfileUseCase,
    private val getAddresses: GetMemberAddressesUseCase,
    private val saveAddress: SaveMemberAddressUseCase,
    private val deleteAddress: DeleteMemberAddressUseCase,
    private val getCoupons: GetMemberCouponsUseCase,
    private val getOffers: GetCouponOffersUseCase,
    private val downloadCoupon: DownloadCouponUseCase,
    private val redeemCoupon: RedeemCouponUseCase,
    private val getPoints: GetMemberPointsUseCase,
    private val getWithdrawalCheck: GetWithdrawalCheckUseCase,
    private val withdraw: WithdrawMemberUseCase,
) : ViewModel() {
    private var withdrawalRequestActive = false
    private val mutableState = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = mutableState.asStateFlow()

    override fun onCleared() {
        mutableState.value = AccountUiState()
        super.onCleared()
    }

    fun load(page: AccountPage) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(page = page, loading = true, error = null, message = null)
            try {
                val result = when (page) {
                    AccountPage.PROFILE -> getProfile().let { mutableState.value = mutableState.value.copy(profile = it, business = it.business) }
                    AccountPage.SOCIAL -> mutableState.value = mutableState.value.copy(socialAccounts = getSocial())
                    AccountPage.BUSINESS -> getProfile().let { mutableState.value = mutableState.value.copy(business = it.business) }
                    AccountPage.ADDRESSES -> mutableState.value = mutableState.value.copy(addresses = getAddresses())
                    AccountPage.COUPONS -> mutableState.value = mutableState.value.copy(coupons = getCoupons())
                    AccountPage.OFFERS -> mutableState.value = mutableState.value.copy(offers = getOffers())
                    AccountPage.POINTS -> mutableState.value = mutableState.value.copy(points = getPoints())
                    AccountPage.WITHDRAWAL -> mutableState.value = mutableState.value.copy(withdrawal = getWithdrawalCheck())
                }
                result
                mutableState.value = mutableState.value.copy(loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "요청을 처리하지 못했습니다.")
            }
        }
    }

    fun changeName(name: String) = mutate(AccountPage.PROFILE) { updateName(name) }
    fun changeMarketingConsent(agreed: Boolean) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null, message = null)
            try {
                val consent = marketingConsent(agreed)
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    message = "변경사항을 저장했습니다.",
                    profile = mutableState.value.profile?.copy(marketingAgreed = consent.agreed),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "요청을 처리하지 못했습니다.")
            }
        }
    }
    fun changePassword(current: String, new: String) = mutate(AccountPage.PROFILE) { updatePassword(current, new) }
    fun linkSocialAccount(provider: String, token: String) = mutate(AccountPage.SOCIAL) { linkSocial(provider, token) }
    fun unlinkSocialAccount(provider: String) = mutate(AccountPage.SOCIAL) { unlinkSocial(provider) }
    fun saveBusiness(number: String, company: String, representative: String) = mutate(AccountPage.BUSINESS) { saveBusinessProfile(number, company, representative) }
    fun removeBusiness() = mutate(AccountPage.BUSINESS) { deleteBusiness() }
    fun saveAddress(input: AddressInput, id: Long? = null) {
        if (id == null && mutableState.value.addresses.size >= 10) {
            mutableState.value = mutableState.value.copy(error = "배송지는 최대 10개까지 등록할 수 있습니다.")
            return
        }
        mutate(AccountPage.ADDRESSES) { saveAddress(input, id) }
    }
    fun removeAddress(id: Long) = mutate(AccountPage.ADDRESSES) { deleteAddress(id) }
    fun claimCoupon(id: Long) = mutate(AccountPage.OFFERS) { downloadCoupon(id) }
    fun redeem(code: String) = mutate(AccountPage.COUPONS) { redeemCoupon(code) }
    fun refreshPoints() = load(AccountPage.POINTS)

    fun loadNextPointsPage() {
        viewModelScope.launch {
            val currentPoints = mutableState.value.points ?: return@launch
            if (mutableState.value.loading || currentPoints.page + 1 >= currentPoints.totalPages) return@launch
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            try {
                val nextPage = getPoints(currentPoints.page + 1, currentPoints.size)
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    points = nextPage.copy(history = currentPoints.history + nextPage.history),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "적립금 내역을 불러오지 못했습니다.")
            }
        }
    }

    fun withdrawMember(password: String?, reason: String?, detail: String?, onSessionCleanup: suspend () -> Unit) {
        if (withdrawalRequestActive) return
        withdrawalRequestActive = true
        mutableState.value = mutableState.value.copy(withdrawing = true, error = null)
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val check = mutableState.value.withdrawal ?: getWithdrawalCheck()
                if (!check.withdrawable) {
                    mutableState.value = mutableState.value.copy(
                        withdrawing = false,
                        withdrawal = check,
                        error = "진행 중인 주문이 있어 탈퇴할 수 없습니다.",
                    )
                    return@launch
                }
                if (check.passwordRequired && password.isNullOrBlank()) {
                    mutableState.value = mutableState.value.copy(withdrawing = false, error = "현재 비밀번호를 입력해 주세요.")
                    return@launch
                }
                withdraw(WithdrawalInput(password, reason, detail))
                completeWithdrawal(onSessionCleanup) {
                    mutableState.value = AccountUiState(page = AccountPage.WITHDRAWAL, message = "탈퇴가 완료되었습니다.")
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(withdrawing = false)
                throw cancelled
            } catch (failure: Exception) {
                val latest = runCatching { getWithdrawalCheck() }.getOrNull()
                mutableState.value = mutableState.value.copy(
                    withdrawing = false,
                    withdrawal = latest ?: mutableState.value.withdrawal,
                    error = failure.message ?: "탈퇴 요청을 처리하지 못했습니다.",
                )
            } finally {
                withdrawalRequestActive = false
            }
        }
    }

    private fun mutate(page: AccountPage, operation: suspend () -> Any?) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null, message = null)
            try {
                operation()
                mutableState.value = mutableState.value.copy(loading = false, message = "변경사항을 저장했습니다.")
                load(page)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "요청을 처리하지 못했습니다.")
            }
        }
    }
}

internal suspend fun completeWithdrawal(onSessionCleanup: suspend () -> Unit, onSuccess: () -> Unit) {
    onSessionCleanup()
    onSuccess()
}
