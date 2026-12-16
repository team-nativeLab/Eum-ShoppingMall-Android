package com.nativelap.eumshoppingmall.feature.support.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.GetCompanyUseCase
import com.nativelap.eumshoppingmall.core.domain.GetFaqsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetFixedContentUseCase
import com.nativelap.eumshoppingmall.core.domain.GetLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.GetLegalDocumentVersionsUseCase
import com.nativelap.eumshoppingmall.core.domain.GetNoticeUseCase
import com.nativelap.eumshoppingmall.core.domain.GetNoticesUseCase
import com.nativelap.eumshoppingmall.core.domain.GetShippingPolicyUseCase
import com.nativelap.eumshoppingmall.core.domain.SubmitGuestInquiryUseCase
import com.nativelap.eumshoppingmall.core.domain.SupportContentFailure
import com.nativelap.eumshoppingmall.core.model.CompanyInfo
import com.nativelap.eumshoppingmall.core.model.Faq
import com.nativelap.eumshoppingmall.core.model.FixedContent
import com.nativelap.eumshoppingmall.core.model.InquiryReceipt
import com.nativelap.eumshoppingmall.core.model.LegalDocument
import com.nativelap.eumshoppingmall.core.model.LegalDocumentVersion
import com.nativelap.eumshoppingmall.core.model.Notice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Empty : LoadState<Nothing>
    data class Data<T>(val value: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

sealed interface InquirySubmitState {
    data object Idle : InquirySubmitState
    data object Submitting : InquirySubmitState
    data class Accepted(val receipt: InquiryReceipt) : InquirySubmitState
    data class Error(val message: String) : InquirySubmitState
}

sealed interface PrivacyConsentPolicyState {
    data object Loading : PrivacyConsentPolicyState
    data class Available(val body: String) : PrivacyConsentPolicyState
    data object NotRegistered : PrivacyConsentPolicyState
    data object EmptyBody : PrivacyConsentPolicyState
    data object Error : PrivacyConsentPolicyState
}

data class SupportApiUiState(
    val faqs: LoadState<List<Faq>> = LoadState.Loading,
    val notices: LoadState<List<Notice>> = LoadState.Loading,
    val supportCompany: LoadState<CompanyInfo> = LoadState.Loading,
    val selectedNotice: LoadState<Notice>? = null,
    val legalDocument: LoadState<LegalDocument>? = null,
    val legalDocumentVersions: LoadState<List<LegalDocumentVersion>>? = null,
    val companyInfo: LoadState<CompanyInfo>? = null,
    val companyContent: LoadState<FixedContent>? = null,
    val fixedContent: LoadState<FixedContent>? = null,
    val privacyConsentPolicy: PrivacyConsentPolicyState = PrivacyConsentPolicyState.Loading,
    val inquirySubmission: InquirySubmitState = InquirySubmitState.Idle,
)

class SupportApiViewModel(
    private val getFaqs: GetFaqsUseCase,
    private val submitInquiry: SubmitGuestInquiryUseCase,
    private val getNotices: GetNoticesUseCase,
    private val getNotice: GetNoticeUseCase,
    private val getDocument: GetLegalDocumentUseCase,
    private val getVersions: GetLegalDocumentVersionsUseCase,
    private val getCompany: GetCompanyUseCase,
    private val getContent: GetFixedContentUseCase,
    private val submitGuestInquiryAction: suspend (String, String, String, String?, String?, Boolean) -> InquiryReceipt =
        { type, title, content, phone, email, agreed -> submitInquiry(type, title, content, phone, email, agreed) },
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SupportApiUiState())
    val uiState = mutableUiState.asStateFlow()
    private var privacyPolicyLoadJob: Job? = null

    fun loadSupportHome() {
        viewModelScope.launch {
            val faqResult = loadState { getFaqs() }
            val noticeResult = loadState { getNotices() }
            val companyResult = loadState { getCompany() }
            mutableUiState.update { it.copy(faqs = faqResult, notices = noticeResult, supportCompany = companyResult) }
        }
    }

    fun loadNotice(id: Long?) {
        if (id == null) {
            mutableUiState.update { it.copy(selectedNotice = null) }
        } else {
            mutableUiState.update { it.copy(selectedNotice = LoadState.Loading) }
            viewModelScope.launch { mutableUiState.update { it.copy(selectedNotice = loadState { getNotice(id) }) } }
        }
    }

    fun loadLegalDocument(type: String) {
        mutableUiState.update { it.copy(legalDocument = LoadState.Loading, legalDocumentVersions = LoadState.Loading) }
        viewModelScope.launch {
            val documentResult = try {
                LoadState.Data(getDocument(type))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: SupportContentFailure) {
                legalDocumentError(failure)
            } catch (_: Exception) {
                LoadState.Error("문서를 불러오지 못했습니다.")
            }
            mutableUiState.update { it.copy(legalDocument = documentResult) }
            val versionsResult = loadState { getVersions(type) }
            mutableUiState.update { it.copy(legalDocumentVersions = versionsResult) }
        }
    }

    fun loadPrivacyConsentPolicy() {
        privacyPolicyLoadJob?.cancel()
        mutableUiState.update { it.copy(privacyConsentPolicy = PrivacyConsentPolicyState.Loading) }
        privacyPolicyLoadJob = viewModelScope.launch {
            val requestJob = currentCoroutineContext()[Job]
            val result = try {
                val body = getDocument("privacy").content?.takeIf(String::isNotBlank)
                if (body == null) PrivacyConsentPolicyState.EmptyBody else PrivacyConsentPolicyState.Available(body)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: SupportContentFailure) {
                if (failure.httpStatus == 404 && failure.code == "LEGAL_DOCUMENT_NOT_FOUND") {
                    PrivacyConsentPolicyState.NotRegistered
                } else {
                    PrivacyConsentPolicyState.Error
                }
            } catch (_: Exception) {
                PrivacyConsentPolicyState.Error
            }
            if (privacyPolicyLoadJob === requestJob) {
                mutableUiState.update { it.copy(privacyConsentPolicy = result) }
            }
        }
    }

    fun loadCompany() {
        mutableUiState.update { it.copy(companyInfo = LoadState.Loading, companyContent = LoadState.Loading) }
        viewModelScope.launch {
            val companyResult = loadState { getCompany() }
            val contentResult = loadState { getContent("company") }
            mutableUiState.update {
                it.copy(
                    companyInfo = companyResult,
                    companyContent = contentResult,
                )
            }
        }
    }

    fun loadFixedContent(code: String) {
        mutableUiState.update { it.copy(fixedContent = LoadState.Loading) }
        viewModelScope.launch { mutableUiState.update { it.copy(fixedContent = loadState { getContent(code) }) } }
    }

    fun submitGuestInquiry(type: String, title: String, content: String, phone: String?, email: String?, privacyAgreed: Boolean) {
        val currentState = mutableUiState.value
        if (!isGuestInquirySubmissionAllowed(
                type,
                title,
                content,
                phone,
                email,
                privacyAgreed,
                currentState.privacyConsentPolicy,
                currentState.inquirySubmission,
            )
        ) {
            return
        }
        mutableUiState.update { it.copy(inquirySubmission = InquirySubmitState.Submitting) }
        viewModelScope.launch {
            val result = try {
                val currentPolicy = mutableUiState.value.privacyConsentPolicy
                if (!hasValidGuestInquiryFields(type, title, content, phone, email, privacyAgreed, currentPolicy)) {
                    mutableUiState.update { it.copy(inquirySubmission = InquirySubmitState.Error("개인정보처리방침 확인과 동의가 필요합니다.")) }
                    return@launch
                }
                InquirySubmitState.Accepted(submitGuestInquiryAction(type, title, content, phone, email, privacyAgreed))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: SupportContentFailure) {
                InquirySubmitState.Error(if (failure.httpStatus == 400 || failure.code == "INVALID_INPUT") "입력한 내용을 확인해 주세요." else "문의 접수에 실패했습니다. 네트워크 연결을 확인해 주세요.")
            } catch (_: Exception) {
                InquirySubmitState.Error("문의 접수에 실패했습니다. 네트워크 연결을 확인해 주세요.")
            }
            mutableUiState.update { it.copy(inquirySubmission = result) }
        }
    }

    private suspend fun <T> loadState(block: suspend () -> T): LoadState<T> = try {
        val result = block()
        if (result is Collection<*> && result.isEmpty()) LoadState.Empty else LoadState.Data(result)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: SupportContentFailure) {
        if (failure.code == "LEGAL_DOCUMENT_NOT_FOUND" && failure.httpStatus == 404) {
            LoadState.Error("등록된 문서가 없습니다.")
        } else {
            LoadState.Error("콘텐츠를 불러오지 못했습니다.")
        }
    } catch (_: Exception) {
        LoadState.Error("콘텐츠를 불러오지 못했습니다.")
    }

    private fun legalDocumentError(failure: SupportContentFailure): LoadState.Error = if (failure.code == "LEGAL_DOCUMENT_NOT_FOUND" && failure.httpStatus == 404) {
        LoadState.Error("등록된 문서가 없습니다.")
    } else {
        LoadState.Error("문서를 불러오지 못했습니다.")
    }
}

internal fun isGuestInquirySubmissionAllowed(
    type: String,
    title: String,
    content: String,
    phone: String?,
    email: String?,
    privacyAgreed: Boolean,
    policy: PrivacyConsentPolicyState,
    submitState: InquirySubmitState,
): Boolean = hasValidGuestInquiryFields(type, title, content, phone, email, privacyAgreed, policy) &&
    submitState != InquirySubmitState.Submitting && submitState !is InquirySubmitState.Accepted

private fun hasValidGuestInquiryFields(
    type: String,
    title: String,
    content: String,
    phone: String?,
    email: String?,
    privacyAgreed: Boolean,
    policy: PrivacyConsentPolicyState,
): Boolean = type.isNotBlank() && title.isNotBlank() && content.isNotBlank() &&
    (!phone.isNullOrBlank() || !email.isNullOrBlank()) && privacyAgreed &&
    (policy as? PrivacyConsentPolicyState.Available)?.body?.isNotBlank() == true

val supportFeatureModule = module {
    factory { GetFaqsUseCase(get()) }
    factory { GetNoticesUseCase(get()) }
    factory { GetNoticeUseCase(get()) }
    factory { GetLegalDocumentUseCase(get()) }
    factory { GetLegalDocumentVersionsUseCase(get()) }
    factory { GetCompanyUseCase(get()) }
    factory { GetFixedContentUseCase(get()) }
    factory { GetShippingPolicyUseCase(get()) }
    factory { SubmitGuestInquiryUseCase(get()) }
    viewModel { SupportApiViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}
