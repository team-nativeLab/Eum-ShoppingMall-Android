package com.nativelap.eumshoppingmall.ui.catalog

import com.nativelap.eumshoppingmall.core.model.ShippingPolicy
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyLoadStatus
import com.nativelap.eumshoppingmall.core.model.ShippingPolicySnapshot
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.refreshShippingPolicy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShippingPolicyTest {
    private val availableShippingPolicy = ShippingPolicySnapshot(
        shippingFeeWon = 3_000L,
        freeShippingThresholdWon = 50_000L,
        loadStatus = ShippingPolicyLoadStatus.Available,
    )

    @Test
    fun productBelowThresholdIsNotFreeShippingAndShowsTheStandardFee() {
        assertEquals("배송비 ₩3,000", productShippingFeeLabel(49_999L, availableShippingPolicy))
        assertEquals("₩3,000", productShippingFeeValue(49_999L, availableShippingPolicy))
    }

    @Test
    fun productAtThresholdIsFreeShipping() {
        assertEquals("무료배송", productShippingFeeLabel(50_000L, availableShippingPolicy))
        assertEquals("무료", productShippingFeeValue(50_000L, availableShippingPolicy))
    }

    @Test
    fun productWithUnknownPriceHasNoShippingLabel() {
        assertNull(productShippingFeeLabel(null, availableShippingPolicy))
        assertNull(productShippingFeeValue(null, availableShippingPolicy))
    }

    @Test
    fun loadingPolicyShowsLoadingMessageWithoutInventingShippingFee() {
        val loadingPolicy = ShippingPolicySnapshot()

        assertEquals("배송 정책을 불러오는 중", productShippingFeeLabel(20_000L, loadingPolicy))
        assertNull(cartShippingFeeWon(20_000L, loadingPolicy))
    }

    @Test
    fun cartShippingUsesTheSelectedProductTotalSoItMayDifferFromProductChips() {
        // 상품별로 보면 두 상품 모두 기준 미만이라 칩은 "배송비 ₩3,000"이다.
        // 장바구니는 선택 상품금액 합계로 판정하므로 합계 99,998원은 기준 이상이라 배송비가 0원이다. 이 차이는 의도다.
        assertEquals("배송비 ₩3,000", productShippingFeeLabel(49_999L, availableShippingPolicy))
        assertEquals(0L, cartShippingFeeWon(49_999L + 49_999L, availableShippingPolicy))
    }

    @Test
    fun cartBelowThresholdChargesTheStandardFee() {
        assertEquals(3_000L, cartShippingFeeWon(49_999L, availableShippingPolicy))
        assertEquals(0L, cartShippingFeeWon(50_000L, availableShippingPolicy))
    }

    @Test
    fun failedPolicyRefreshKeepsPreviouslyPublishedValuesAvailableForDisplay() {
        ShippingPolicyDefaults.publish(
            ShippingPolicy(3_000L, 50_000L, false, 0L, 0L, 0L, 0L),
        )

        ShippingPolicyDefaults.markLoading()
        assertEquals(3_000L, ShippingPolicyDefaults.state.value.shippingFeeWon)
        assertEquals(ShippingPolicyLoadStatus.Loading, ShippingPolicyDefaults.state.value.loadStatus)

        ShippingPolicyDefaults.markError()
        val failedRefreshSnapshot = ShippingPolicyDefaults.state.value
        assertEquals(3_000L, failedRefreshSnapshot.shippingFeeWon)
        assertEquals(50_000L, failedRefreshSnapshot.freeShippingThresholdWon)
        assertEquals(ShippingPolicyLoadStatus.Error, failedRefreshSnapshot.loadStatus)
        assertEquals("배송비 ₩3,000", productShippingFeeLabel(49_999L, failedRefreshSnapshot))
    }

    @Test
    fun cancelledPolicyRefreshRestoresErrorStateAndKeepsPreviouslyPublishedValues() = runBlocking {
        ShippingPolicyDefaults.publish(
            ShippingPolicy(3_000L, 50_000L, false, 0L, 0L, 0L, 0L),
        )
        val requestStarted = CompletableDeferred<Unit>()

        val refreshJob = launch {
            refreshShippingPolicy {
                requestStarted.complete(Unit)
                awaitCancellation()
            }
        }

        requestStarted.await()
        assertEquals(ShippingPolicyLoadStatus.Loading, ShippingPolicyDefaults.state.value.loadStatus)
        assertEquals(3_000L, ShippingPolicyDefaults.state.value.shippingFeeWon)

        refreshJob.cancelAndJoin()

        val cancelledSnapshot = ShippingPolicyDefaults.state.value
        assertEquals(ShippingPolicyLoadStatus.Error, cancelledSnapshot.loadStatus)
        assertEquals(3_000L, cancelledSnapshot.shippingFeeWon)
        assertEquals(50_000L, cancelledSnapshot.freeShippingThresholdWon)
    }
}
