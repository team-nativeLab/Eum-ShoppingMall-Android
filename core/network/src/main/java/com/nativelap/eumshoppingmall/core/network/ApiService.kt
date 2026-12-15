package com.nativelap.eumshoppingmall.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("api/v1/app/config")
    suspend fun getAppConfig(): Response<ApiEnvelope<ApiAppConfig>>

    @POST("api/v1/support/inquiries")
    suspend fun createInquiry(@Body request: ApiInquiryRequest): Response<ApiEnvelope<ApiInquiry>>

    @GET("api/v1/notices")
    suspend fun getNotices(@Query("page") page: Int = 0, @Query("size") size: Int = 20, @Query("sort") sort: String = "id,DESC"): Response<ApiEnvelope<ApiPage<ApiNotice>>>

    @GET("api/v1/notices/{noticeId}")
    suspend fun getNotice(@Path("noticeId") noticeId: Long): Response<ApiEnvelope<ApiNotice>>

    @GET("api/v1/faqs")
    suspend fun getFaqs(): Response<ApiEnvelope<List<ApiFaq>>>

    @GET("api/v1/legal-documents/{type}")
    suspend fun getLegalDocument(@Path("type") type: String): Response<ApiEnvelope<ApiLegalDocument>>

    @GET("api/v1/legal-documents/{type}/versions")
    suspend fun getLegalDocumentVersions(@Path("type") type: String): Response<ApiEnvelope<List<ApiLegalDocumentVersion>>>

    @GET("api/v1/company")
    suspend fun getCompany(): Response<ApiEnvelope<ApiCompany>>

    @GET("api/v1/contents/{code}")
    suspend fun getFixedContent(@Path("code") code: String): Response<ApiEnvelope<ApiFixedContent>>

    @GET("api/v1/discount-policy")
    suspend fun getDiscountPolicy(): Response<ApiEnvelope<ApiDiscountPolicy>>

    @GET("api/v1/shipping-policy")
    suspend fun getShippingPolicy(): Response<ApiEnvelope<ApiShippingPolicy>>
}
