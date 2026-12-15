package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiAppConfig
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiService

interface AppConfigRemoteDataSource {
    suspend fun getAppConfig(): ApiAppConfig
}

class AppConfigRemoteDataSourceImpl(
    private val apiService: ApiService,
    private val apiExecutor: ApiExecutor,
) : AppConfigRemoteDataSource {
    override suspend fun getAppConfig(): ApiAppConfig = apiExecutor.execute { apiService.getAppConfig() }
}
