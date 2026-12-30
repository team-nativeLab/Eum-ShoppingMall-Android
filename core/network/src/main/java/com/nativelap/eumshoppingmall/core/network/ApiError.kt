package com.nativelap.eumshoppingmall.core.network

sealed class ApiError(
    open val httpStatus: Int? = null,
    open val code: String? = null,
    open val message: String? = null,
    open val fieldErrors: List<ApiFieldError> = emptyList(),
    open val retryAfter: String? = null,
) {
    data class Http(
        override val httpStatus: Int,
        override val code: String?,
        override val message: String?,
        override val fieldErrors: List<ApiFieldError>,
        override val retryAfter: String? = null,
    ) : ApiError(httpStatus, code, message, fieldErrors, retryAfter)

    data class Rejected(
        override val httpStatus: Int,
        override val code: String?,
        override val message: String?,
        override val fieldErrors: List<ApiFieldError>,
        override val retryAfter: String? = null,
    ) : ApiError(httpStatus, code, message, fieldErrors, retryAfter)

    data class InvalidResponse(
        override val httpStatus: Int?,
        override val message: String?,
    ) : ApiError(httpStatus = httpStatus, message = message)

    data class Network(override val message: String?, override val retryAfter: String? = null) : ApiError(message = message, retryAfter = retryAfter)
}

class ApiException(val error: ApiError) : Exception(error.message)
