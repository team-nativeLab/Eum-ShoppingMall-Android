package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    @SerialName("success") val success: Boolean? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: T? = null,
    @SerialName("errors") val errors: List<ApiFieldError>? = null,
    @SerialName("timestamp") val timestamp: String? = null,
)

@Serializable
data class ApiFieldError(
    @SerialName("field") val field: String? = null,
    @SerialName("reason") val reason: String? = null,
)

@Serializable
data class ApiAppConfig(
    @SerialName("minVersion") val minVersion: String? = null,
    @SerialName("latestVersion") val latestVersion: String? = null,
    @SerialName("maintenance") val maintenance: Boolean? = null,
    @SerialName("maintenanceMessage") val maintenanceMessage: String? = null,
)

@Serializable
data class ApiPage<T>(
    @SerialName("content") val content: List<T>? = null,
    @SerialName("page") val page: Int? = null,
    @SerialName("size") val size: Int? = null,
    @SerialName("totalElements") val totalElements: Long? = null,
    @SerialName("totalPages") val totalPages: Int? = null,
)
