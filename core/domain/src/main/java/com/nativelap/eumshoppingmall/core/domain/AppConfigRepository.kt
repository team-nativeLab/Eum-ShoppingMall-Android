package com.nativelap.eumshoppingmall.core.domain

import com.nativelap.eumshoppingmall.core.model.AppConfig

interface AppConfigRepository {
    suspend fun getAppConfig(): AppConfig
}

data class AppConfigFailure(
    val httpStatus: Int?,
    val code: String?,
    override val message: String?,
) : Exception(message)
