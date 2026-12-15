package com.nativelap.eumshoppingmall.core.network

import retrofit2.Response
import retrofit2.http.GET

interface ApiService {
    @GET("api/v1/app/config")
    suspend fun getAppConfig(): Response<ApiEnvelope<ApiAppConfig>>
}
