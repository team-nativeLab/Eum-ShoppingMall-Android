package com.nativelap.eumshoppingmall.ui.catalog

import com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyLoadStatus
import com.nativelap.eumshoppingmall.core.model.ShippingPolicySnapshot

internal fun shippingPolicyStatusLabel(policySnapshot: ShippingPolicySnapshot = ShippingPolicyDefaults.state.value): String = when (policySnapshot.loadStatus) {
    ShippingPolicyLoadStatus.Loading -> "배송 정책을 불러오는 중"
    ShippingPolicyLoadStatus.Available -> ""
    ShippingPolicyLoadStatus.Empty -> "배송 정책을 준비 중입니다"
    ShippingPolicyLoadStatus.Error -> "배송 정책을 불러오지 못했습니다"
}

/**
 * 상품 목록 칩·상품 상세 배송 문구. 상품 판매가가 기준 이상이면 "무료배송", 미만이면 "배송비 ₩3,000"이다.
 * 판매가를 모르면 null이다.
 */
internal fun productShippingFeeLabel(unitPriceWon: Long?, policySnapshot: ShippingPolicySnapshot = ShippingPolicyDefaults.state.value): String? = shippingPolicyLabel(unitPriceWon, freeLabel = "무료배송", policySnapshot)

/** 상품 상세 배송비 행의 값. 기준 이상이면 "무료", 미만이면 기본 배송비 금액이다. */
internal fun productShippingFeeValue(unitPriceWon: Long?, policySnapshot: ShippingPolicySnapshot = ShippingPolicyDefaults.state.value): String? = shippingPolicyLabel(unitPriceWon, freeLabel = "무료", policySnapshot)

/**
 * 장바구니 배송비. 선택한 상품금액 합계 기준으로 판정한다.
 * 그래서 상품별 칩의 기준과 달라도 된다(합계가 기준 이상이면 상품 하나가 기준 미만이어도 무료).
 */
internal fun cartShippingFeeWon(productTotalWon: Long, policySnapshot: ShippingPolicySnapshot = ShippingPolicyDefaults.state.value): Long? {
    val threshold = policySnapshot.freeShippingThresholdWon ?: return null
    val fee = policySnapshot.shippingFeeWon ?: return null
    return if (productTotalWon >= threshold) 0L else fee
}

private fun shippingPolicyLabel(unitPriceWon: Long?, freeLabel: String, policySnapshot: ShippingPolicySnapshot): String? {
    val threshold = policySnapshot.freeShippingThresholdWon
    val fee = policySnapshot.shippingFeeWon
    if (threshold == null || fee == null) return shippingPolicyStatusLabel(policySnapshot)
    val price = unitPriceWon ?: return null
    if (price >= threshold) return freeLabel
    val formattedFee = formatWonLabel(fee)
    return if (freeLabel == "무료") formattedFee else "배송비 $formattedFee"
}
