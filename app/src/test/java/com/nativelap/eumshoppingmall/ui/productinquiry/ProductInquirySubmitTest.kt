package com.nativelap.eumshoppingmall.ui.productinquiry

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductInquirySubmitTest {
    @Test
    fun submissionRequiresValidProductIdAndBoundedNonBlankFields() {
        assertEquals(ProductInquirySubmitOutcome.Ready, resolveProductInquirySubmit(42L, "문의", "내용"))
        assertEquals(ProductInquirySubmitOutcome.InvalidInput, resolveProductInquirySubmit(null, "문의", "내용"))
        assertEquals(ProductInquirySubmitOutcome.InvalidInput, resolveProductInquirySubmit(42L, "", "내용"))
        assertEquals(ProductInquirySubmitOutcome.InvalidInput, resolveProductInquirySubmit(42L, "x".repeat(101), "내용"))
    }
}
