package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiLoginRequest
import com.nativelap.eumshoppingmall.core.network.ApiProviderTokenRequest
import com.nativelap.eumshoppingmall.core.network.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.AppAuthApiService

interface AppAuthRemoteDataSource {
    suspend fun login(email: String, password: String): ApiAuthResult
    suspend fun refresh(refreshToken: String): ApiAuthResult
    suspend fun logout(accessToken: String, refreshToken: String)
    suspend fun socialLogin(provider: String, token: String): ApiAuthResult
    suspend fun socialSignup(request: ApiSocialSignupRequest): ApiAuthResult
}

class AppAuthRemoteDataSourceImpl(
    private val service: AppAuthApiService,
    private val executor: ApiExecutor,
) : AppAuthRemoteDataSource {
    override suspend fun login(email: String, password: String): ApiAuthResult = executor.execute {
        service.login(ApiLoginRequest(email, password))
    }

    override suspend fun refresh(refreshToken: String): ApiAuthResult = executor.execute {
        service.refresh(ApiRefreshRequest(refreshToken))
    }

    override suspend fun logout(accessToken: String, refreshToken: String) {
        executor.executeVoid { service.logout("Bearer $accessToken", ApiRefreshRequest(refreshToken)) }
    }

    override suspend fun socialLogin(provider: String, token: String): ApiAuthResult = executor.execute {
        service.socialLogin(provider, ApiProviderTokenRequest(token))
    }
    override suspend fun socialSignup(request: ApiSocialSignupRequest): ApiAuthResult = executor.execute { service.socialSignup(request) }
}
