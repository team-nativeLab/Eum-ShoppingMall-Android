package com.nativelap.eumshoppingmall.feature.support.view

import com.nativelap.eumshoppingmall.core.model.InquiryReceipt
import com.nativelap.eumshoppingmall.feature.support.viewmodel.InquirySubmitState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.PrivacyConsentPolicyState
import com.nativelap.eumshoppingmall.feature.support.viewmodel.isGuestInquirySubmissionAllowed
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InquirySubmitEligibilityTest {
    @Test
    fun submitIsDisabledWhenRequiredFieldsAreBlank() {
        assertFalse(isGuestInquirySubmissionAllowed("기타", "", "문의 내용", "01012345678", "", true, validPolicy, InquirySubmitState.Idle))
        assertFalse(isGuestInquirySubmissionAllowed("기타", "문의 제목", "  ", "", "user@example.com", true, validPolicy, InquirySubmitState.Idle))
        assertFalse(isGuestInquirySubmissionAllowed("", "문의 제목", "문의 내용", "01012345678", "", true, validPolicy, InquirySubmitState.Idle))
    }

    @Test
    fun submitRequiresAvailablePolicyAndConsent() {
        assertFalse(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "01012345678", "", false, validPolicy, InquirySubmitState.Idle))
        assertFalse(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "", "user@example.com", true, PrivacyConsentPolicyState.Error, InquirySubmitState.Idle))
        assertFalse(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "01012345678", "", true, PrivacyConsentPolicyState.EmptyBody, InquirySubmitState.Idle))
        assertTrue(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "01012345678", "", true, validPolicy, InquirySubmitState.Idle))
        assertTrue(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "", "user@example.com", true, validPolicy, InquirySubmitState.Idle))
    }

    @Test
    fun submitIsDisabledWhileSubmittingOrAfterAcceptance() {
        assertFalse(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "01012345678", "", true, validPolicy, InquirySubmitState.Submitting))
        val receipt = InquiryReceipt(id = 1, status = "accepted", createdAt = "")
        assertFalse(isGuestInquirySubmissionAllowed("기타", "제목", "내용", "01012345678", "", true, validPolicy, InquirySubmitState.Accepted(receipt)))
    }

    @Test
    fun developerGuidePlaceholderIsNotTreatedAsPublishedContent() {
        assertTrue(isDevelopmentPlaceholderContent("※ 개발용 목데이터입니다. 실제 약관이 아닙니다.\n- 예시"))
        assertFalse(isDevelopmentPlaceholderContent("배송 및 이용 안내 본문"))
    }

    private companion object {
        val validPolicy = PrivacyConsentPolicyState.Available("개인정보처리방침 본문")
    }
}
