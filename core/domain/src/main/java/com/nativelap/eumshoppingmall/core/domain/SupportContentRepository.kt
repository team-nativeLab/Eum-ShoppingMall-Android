package com.nativelap.eumshoppingmall.core.domain

import com.nativelap.eumshoppingmall.core.model.CompanyInfo
import com.nativelap.eumshoppingmall.core.model.DiscountPolicy
import com.nativelap.eumshoppingmall.core.model.Faq
import com.nativelap.eumshoppingmall.core.model.FixedContent
import com.nativelap.eumshoppingmall.core.model.InquiryReceipt
import com.nativelap.eumshoppingmall.core.model.LegalDocument
import com.nativelap.eumshoppingmall.core.model.LegalDocumentVersion
import com.nativelap.eumshoppingmall.core.model.Notice
import com.nativelap.eumshoppingmall.core.model.ShippingPolicy

interface SupportContentRepository {
    suspend fun submitGuestInquiry(inquiryType: String, title: String, content: String, phone: String?, email: String?, privacyAgreed: Boolean): InquiryReceipt
    suspend fun getNotices(): List<Notice>
    suspend fun getNotice(id: Long): Notice
    suspend fun getFaqs(): List<Faq>
    suspend fun getLegalDocument(type: String): LegalDocument
    suspend fun getLegalDocumentVersions(type: String): List<LegalDocumentVersion>
    suspend fun getCompany(): CompanyInfo
    suspend fun getContent(code: String): FixedContent
    suspend fun getDiscountPolicy(): DiscountPolicy
    suspend fun getShippingPolicy(): ShippingPolicy
}

class SupportContentFailure(val httpStatus: Int?, val code: String?, override val message: String?) : Exception(message)

class SubmitGuestInquiryUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke(type: String, title: String, content: String, phone: String?, email: String?, agreed: Boolean): InquiryReceipt {
        require(agreed) { "Privacy consent is required for guest inquiry submission." }
        return repository.submitGuestInquiry(type, title, content, phone, email, privacyAgreed = agreed)
    }
}

class GetFaqsUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke() = repository.getFaqs()
}

class GetNoticesUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke() = repository.getNotices()
}
class GetNoticeUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke(id: Long) = repository.getNotice(id)
}
class GetLegalDocumentUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke(type: String) = repository.getLegalDocument(type)
}
class GetLegalDocumentVersionsUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke(type: String) = repository.getLegalDocumentVersions(type)
}
class GetCompanyUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke() = repository.getCompany()
}
class GetFixedContentUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke(code: String) = repository.getContent(code)
}
class GetDiscountPolicyUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke() = repository.getDiscountPolicy()
}
class GetShippingPolicyUseCase(private val repository: SupportContentRepository) {
    suspend operator fun invoke() = repository.getShippingPolicy()
}
