package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiCompany
import com.nativelap.eumshoppingmall.core.network.ApiDiscountPolicy
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiFaq
import com.nativelap.eumshoppingmall.core.network.ApiFixedContent
import com.nativelap.eumshoppingmall.core.network.ApiInquiry
import com.nativelap.eumshoppingmall.core.network.ApiInquiryRequest
import com.nativelap.eumshoppingmall.core.network.ApiLegalDocument
import com.nativelap.eumshoppingmall.core.network.ApiLegalDocumentVersion
import com.nativelap.eumshoppingmall.core.network.ApiNotice
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.ApiShippingPolicy

interface SupportContentRemoteDataSource {
    suspend fun submit(request: ApiInquiryRequest): ApiInquiry
    suspend fun notices(): List<ApiNotice>
    suspend fun notice(id: Long): ApiNotice
    suspend fun faqs(): List<ApiFaq>
    suspend fun legalDocument(type: String): ApiLegalDocument
    suspend fun legalVersions(type: String): List<ApiLegalDocumentVersion>
    suspend fun company(): ApiCompany
    suspend fun content(code: String): ApiFixedContent
    suspend fun discountPolicy(): ApiDiscountPolicy
    suspend fun shippingPolicy(): ApiShippingPolicy
}

class SupportContentRemoteDataSourceImpl(private val api: ApiService, private val executor: ApiExecutor) : SupportContentRemoteDataSource {
    override suspend fun submit(request: ApiInquiryRequest) = executor.execute { api.createInquiry(request) }
    override suspend fun notices() = executor.execute { api.getNotices() }.content.orEmpty()
    override suspend fun notice(id: Long) = executor.execute { api.getNotice(id) }
    override suspend fun faqs() = executor.execute { api.getFaqs() }
    override suspend fun legalDocument(type: String) = executor.execute { api.getLegalDocument(type) }
    override suspend fun legalVersions(type: String) = executor.execute { api.getLegalDocumentVersions(type) }
    override suspend fun company() = executor.execute { api.getCompany() }
    override suspend fun content(code: String) = executor.execute { api.getFixedContent(code) }
    override suspend fun discountPolicy() = executor.execute { api.getDiscountPolicy() }
    override suspend fun shippingPolicy() = executor.execute { api.getShippingPolicy() }
}
