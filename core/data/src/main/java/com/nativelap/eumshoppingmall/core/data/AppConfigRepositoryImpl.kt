package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigFailure
import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.model.AppConfig
import com.nativelap.eumshoppingmall.core.network.ApiException

class AppConfigRepositoryImpl(private val remoteDataSource: AppConfigRemoteDataSource) : AppConfigRepository {
    override suspend fun getAppConfig(): AppConfig = try {
        remoteDataSource.getAppConfig().toDomain()
    } catch (exception: ApiException) {
        throw AppConfigFailure(exception.error.httpStatus, exception.error.code, exception.error.message)
    }
}
