package com.nativelap.eumshoppingmall.feature.support.viewmodel

import com.nativelap.eumshoppingmall.core.domain.GetCompanyUseCase
import com.nativelap.eumshoppingmall.core.domain.GetFaqsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetFixedContentUseCase
import com.nativelap.eumshoppingmall.core.domain.GetLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.GetLegalDocumentVersionsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetNoticeUseCase
import com.nativelap.eumshoppingmall.core.domain.GetNoticesUseCase
import com.nativelap.eumshoppingmall.core.domain.SubmitGuestInquiryUseCase
import com.nativelap.eumshoppingmall.core.domain.SupportContentFailure
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import com.nativelap.eumshoppingmall.core.model.CompanyInfo
import com.nativelap.eumshoppingmall.core.model.DiscountPolicy
import com.nativelap.eumshoppingmall.core.model.Faq
import com.nativelap.eumshoppingmall.core.model.FixedContent
import com.nativelap.eumshoppingmall.core.model.InquiryReceipt
import com.nativelap.eumshoppingmall.core.model.LegalDocument
import com.nativelap.eumshoppingmall.core.model.LegalDocumentVersion
import com.nativelap.eumshoppingmall.core.model.Notice
import com.nativelap.eumshoppingmall.core.model.ShippingPolicy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SupportApiViewModelInquirySubmissionTest {
    @Test
    fun requiredFieldsAreCheckedBeforeSubmitUseCaseIsCalled() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeSupportContentRepository()
            val viewModel = createViewModel(repository)
            viewModel.loadPrivacyConsentPolicy()
            advanceUntilIdle()

            val valid = InquiryInput("상품", "가격 문의", "상품 가격을 알려 주세요.", "01012345678", null, true)
            val invalidInputs = listOf(
                valid.copy(type = " "),
                valid.copy(title = " "),
                valid.copy(content = " "),
                valid.copy(phone = null),
            )

            invalidInputs.forEach { input ->
                viewModel.submitGuestInquiry(input.type, input.title, input.content, input.phone, input.email, input.privacyAgreed)
            }
            advanceUntilIdle()

            assertEquals(0, repository.submissionCalls)
            assertEquals(InquirySubmitState.Idle, viewModel.uiState.value.inquirySubmission)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun policyErrorNotRegisteredEmptyBodyAndMissingConsentNeverCallSubmitUseCase() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val cases = listOf(
                PolicyCase(
                    failure = SupportContentFailure(503, "UNAVAILABLE", "offline"),
                    expectedState = PrivacyConsentPolicyState.Error,
                ),
                PolicyCase(
                    failure = SupportContentFailure(404, "LEGAL_DOCUMENT_NOT_FOUND", "missing"),
                    expectedState = PrivacyConsentPolicyState.NotRegistered,
                ),
                PolicyCase(
                    document = LegalDocument("privacy", null, " ", null, null),
                    expectedState = PrivacyConsentPolicyState.EmptyBody,
                ),
            )

            cases.forEach { case ->
                val repository = FakeSupportContentRepository(
                    privacyDocument = case.document,
                    privacyFailure = case.failure,
                )
                val viewModel = createViewModel(repository)
                viewModel.loadPrivacyConsentPolicy()
                advanceUntilIdle()

                assertEquals(case.expectedState, viewModel.uiState.value.privacyConsentPolicy)
                submitValidInput(viewModel, privacyAgreed = true)
                advanceUntilIdle()
                assertEquals(0, repository.submissionCalls)
            }

            val repository = FakeSupportContentRepository()
            val viewModel = createViewModel(repository)
            viewModel.loadPrivacyConsentPolicy()
            advanceUntilIdle()
            submitValidInput(viewModel, privacyAgreed = false)
            advanceUntilIdle()

            assertEquals(0, repository.submissionCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun validSubmissionCallsUseCaseOnceAndBlocksDuplicatesWhileInFlightAndAfterAcceptance() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val receipt = InquiryReceipt(id = 7, status = "accepted", createdAt = "2026-12-16T00:00:00Z")
            val completion = CompletableDeferred<InquiryReceipt>()
            val repository = FakeSupportContentRepository(submission = { completion.await() })
            val viewModel = createViewModel(repository)
            viewModel.loadPrivacyConsentPolicy()
            advanceUntilIdle()

            submitValidInput(viewModel, privacyAgreed = true)
            runCurrent()
            assertEquals(1, repository.submissionCalls)
            assertEquals(InquirySubmitState.Submitting, viewModel.uiState.value.inquirySubmission)

            submitValidInput(viewModel, privacyAgreed = true)
            runCurrent()
            assertEquals(1, repository.submissionCalls)

            completion.complete(receipt)
            advanceUntilIdle()
            assertEquals(InquirySubmitState.Accepted(receipt), viewModel.uiState.value.inquirySubmission)

            submitValidInput(viewModel, privacyAgreed = true)
            runCurrent()
            assertEquals(1, repository.submissionCalls)
            assertTrue(viewModel.uiState.value.inquirySubmission is InquirySubmitState.Accepted)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun submitValidInput(viewModel: SupportApiViewModel, privacyAgreed: Boolean) {
        viewModel.submitGuestInquiry(
            type = "상품",
            title = "가격 문의",
            content = "상품 가격을 알려 주세요.",
            phone = "01012345678",
            email = null,
            privacyAgreed = privacyAgreed,
        )
    }

    private fun createViewModel(repository: FakeSupportContentRepository) = SupportApiViewModel(
        getFaqs = GetFaqsUseCase(repository),
        submitInquiry = SubmitGuestInquiryUseCase(repository),
        getNotices = GetNoticesUseCase(repository),
        getNotice = GetNoticeUseCase(repository),
        getDocument = GetLegalDocumentUseCase(repository),
        getVersions = GetLegalDocumentVersionsUseCase(repository),
        getCompany = GetCompanyUseCase(repository),
        getContent = GetFixedContentUseCase(repository),
    )

    private data class InquiryInput(
        val type: String,
        val title: String,
        val content: String,
        val phone: String?,
        val email: String?,
        val privacyAgreed: Boolean,
    )

    private data class PolicyCase(
        val document: LegalDocument = LegalDocument("privacy", null, "유효한 개인정보처리방침", null, null),
        val failure: SupportContentFailure? = null,
        val expectedState: PrivacyConsentPolicyState,
    )

    private class FakeSupportContentRepository(
        private val privacyDocument: LegalDocument = LegalDocument("privacy", null, "유효한 개인정보처리방침", null, null),
        private val privacyFailure: SupportContentFailure? = null,
        private val submission: suspend () -> InquiryReceipt = {
            InquiryReceipt(id = 7, status = "accepted", createdAt = "2026-12-16T00:00:00Z")
        },
    ) : SupportContentRepository {
        var submissionCalls = 0
            private set

        override suspend fun submitGuestInquiry(
            inquiryType: String,
            title: String,
            content: String,
            phone: String?,
            email: String?,
            privacyAgreed: Boolean,
        ): InquiryReceipt {
            submissionCalls += 1
            return submission()
        }

        override suspend fun getLegalDocument(type: String): LegalDocument {
            privacyFailure?.let { throw it }
            return privacyDocument
        }

        override suspend fun getNotices(): List<Notice> = error("Not used by this test")

        override suspend fun getNotice(id: Long): Notice = error("Not used by this test")

        override suspend fun getFaqs(): List<Faq> = error("Not used by this test")

        override suspend fun getLegalDocumentVersions(type: String): List<LegalDocumentVersion> = error("Not used by this test")

        override suspend fun getCompany(): CompanyInfo = error("Not used by this test")

        override suspend fun getContent(code: String): FixedContent = error("Not used by this test")

        override suspend fun getDiscountPolicy(): DiscountPolicy = error("Not used by this test")

        override suspend fun getShippingPolicy(): ShippingPolicy = error("Not used by this test")
    }
}
