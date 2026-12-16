package com.nativelap.eumshoppingmall.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.GetDiscountPolicyUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.text.NumberFormat
import java.util.Locale

sealed interface EventDiscountUiState {
    data object Loading : EventDiscountUiState
    data object Empty : EventDiscountUiState
    data class Data(val benefit: String) : EventDiscountUiState
    data object Error : EventDiscountUiState
}

class DiscountPolicyViewModel(private val getDiscountPolicy: GetDiscountPolicyUseCase) : ViewModel() {
    private val mutableUiState = MutableStateFlow<EventDiscountUiState>(EventDiscountUiState.Loading)
    val uiState = mutableUiState.asStateFlow()

    fun load() {
        mutableUiState.value = EventDiscountUiState.Loading
        viewModelScope.launch {
            mutableUiState.value = try {
                val policy = getDiscountPolicy()
                val business = policy.business?.takeIf { it.enabled }?.let { discount ->
                    val categories = if (discount.categoryIds.isEmpty()) "서버 지정 없음" else discount.categoryIds.joinToString()
                    "사업자 회원 ${discount.rate}% 할인 · 범위 ${discount.scope} · 대상 카테고리 ID $categories · 쿠폰 중복 ${if (discount.couponStacking) "가능" else "불가"}"
                }
                val first = policy.firstPurchase?.takeIf { it.enabled }?.let { discount ->
                    val benefit = "${discount.benefitValue}${if (discount.benefitType == "RATE") "%" else "원"}"
                    val minimumOrder = formatWon(discount.minimumOrderAmount)
                    val maximumDiscount = discount.maxDiscountAmount?.let(::formatWon) ?: "제한 없음"
                    "첫 구매 할인 $benefit · 최소 주문 $minimumOrder · 최대 할인 $maximumDiscount · 쿠폰 중복 ${if (discount.couponStacking) "가능" else "불가"}"
                }
                val coupon = policy.coupon?.let { rules ->
                    "쿠폰: 상품·주문 ${if (rules.allowProductAndOrderCoupon) "함께 사용 가능" else "중복 사용 불가"} · 포인트 함께 사용 ${if (rules.allowCouponWithPoints) "가능" else "불가"} · 취소 시 복원 ${if (rules.restoreOnCancel) "가능" else "불가"} · 전체 반품 시 복원 ${if (rules.restoreOnFullReturn) "가능" else "불가"}"
                }
                listOfNotNull(business, first, coupon).takeIf { it.isNotEmpty() }?.joinToString("\n")?.let(EventDiscountUiState::Data) ?: EventDiscountUiState.Empty
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                EventDiscountUiState.Error
            }
        }
    }
}

private fun formatWon(amount: Long): String = "₩${NumberFormat.getIntegerInstance(Locale.KOREA).format(amount)}"

val eventsFeatureModule = module {
    factory { GetDiscountPolicyUseCase(get()) }
    viewModel { DiscountPolicyViewModel(get()) }
}
