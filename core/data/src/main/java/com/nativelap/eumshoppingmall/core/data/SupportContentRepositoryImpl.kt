package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.SupportContentFailure
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import com.nativelap.eumshoppingmall.core.model.BusinessDiscount
import com.nativelap.eumshoppingmall.core.model.CompanyInfo
import com.nativelap.eumshoppingmall.core.model.CouponPolicy
import com.nativelap.eumshoppingmall.core.model.DiscountPolicy
import com.nativelap.eumshoppingmall.core.model.Faq
import com.nativelap.eumshoppingmall.core.model.FirstPurchaseDiscount
import com.nativelap.eumshoppingmall.core.model.FixedContent
import com.nativelap.eumshoppingmall.core.model.InquiryReceipt
import com.nativelap.eumshoppingmall.core.model.LegalDocument
import com.nativelap.eumshoppingmall.core.model.LegalDocumentVersion
import com.nativelap.eumshoppingmall.core.model.Notice
import com.nativelap.eumshoppingmall.core.model.ShippingPolicy
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiInquiryRequest

class SupportContentRepositoryImpl(private val remote: SupportContentRemoteDataSource) : SupportContentRepository {
    override suspend fun submitGuestInquiry(inquiryType: String, title: String, content: String, phone: String?, email: String?, privacyAgreed: Boolean) = mapped { remote.submit(ApiInquiryRequest(inquiryType, title, content, phone, email, privacyAgreed)).let { InquiryReceipt(it.id, it.status, it.createdAt) } }
    override suspend fun getNotices() = mapped { remote.notices().map { Notice(it.id, it.title, it.content, it.createdAt, it.publishedAt, it.pinned) } }
    override suspend fun getNotice(id: Long) = mapped { remote.notice(id).let { Notice(it.id, it.title, it.content, it.createdAt, it.publishedAt, it.pinned) } }
    override suspend fun getFaqs() = mapped { remote.faqs().map { Faq(it.id, it.category, it.question, it.answer) } }
    override suspend fun getLegalDocument(type: String) = mapped { remote.legalDocument(type).toModel() }
    override suspend fun getLegalDocumentVersions(type: String) = mapped { remote.legalVersions(type).map { LegalDocumentVersion(it.version, it.title, it.effectiveAt, it.current) } }
    override suspend fun getCompany() = mapped { remote.company().let { CompanyInfo(it.companyName, it.representative, it.businessRegistrationNumber, it.mailOrderSalesNumber, it.address, it.email, it.quoteEmail, it.privacyOfficer, it.customerCenterPhone, it.customerCenterTel, it.customerCenterHours) } }
    override suspend fun getContent(code: String) = mapped { remote.content(code).let { FixedContent(it.code, it.title, it.body, it.updatedAt) } }
    override suspend fun getDiscountPolicy() = mapped {
        remote.discountPolicy().let { policy ->
            DiscountPolicy(
                policy.business?.let { BusinessDiscount(it.enabled, it.rate, it.scope, it.categoryIds, it.couponStacking) },
                policy.firstPurchase?.let { FirstPurchaseDiscount(it.enabled, it.benefitType, it.benefitValue, it.maxDiscountAmount, it.minimumOrderAmount, it.couponStacking) },
                policy.coupon?.let { CouponPolicy(it.allowProductAndOrderCoupon, it.allowCouponWithPoints, it.restoreOnCancel, it.restoreOnFullReturn) },
            )
        }
    }
    override suspend fun getShippingPolicy() = mapped {
        remote.shippingPolicy().let {
            val policy = ShippingPolicy(it.shippingFee, it.freeShippingThreshold, it.remoteAreaFeeEnabled, it.jejuExtraFee, it.islandExtraFee, it.returnShippingFee, it.exchangeShippingFee)
            com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults.publish(policy)
            policy
        }
    }
}

private suspend fun <T> mapped(block: suspend () -> T): T = try {
    block()
} catch (exception: ApiException) {
    throw SupportContentFailure(exception.error.httpStatus, exception.error.code, exception.error.message)
}

private fun com.nativelap.eumshoppingmall.core.network.ApiLegalDocument.toModel() = LegalDocument(type, title, body, version, effectiveAt)
