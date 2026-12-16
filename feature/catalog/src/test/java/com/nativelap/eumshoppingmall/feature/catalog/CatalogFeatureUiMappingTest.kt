package com.nativelap.eumshoppingmall.feature.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogFeatureUiMappingTest {
    @Test
    fun serverStatusAndShippingValuesUseKoreanLabels() {
        assertEquals("판매 중", productStatusLabel("ON_SALE"))
        assertEquals("답변 대기", questionStatusLabel("WAITING"))
        assertEquals("기본 배송비 정책", shippingFeeTypeLabel("DEFAULT"))
        assertEquals("도서산간 우편번호: 40200-40240,23100", shippingIslandRangeText("40200-40240,23100"))
    }

    @Test
    fun serverTimestampsAreLocalizedForDisplay() {
        assertEquals("2026.11.14 09:45", localizedServerDateTime("2026-11-14T09:45:19.702455"))
        assertEquals("날짜 정보 없음", localizedServerDateTime("not-a-date"))
    }
}
