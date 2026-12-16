package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

class ApiErrorParser(private val json: Json) {
    fun fromHttpError(status: Int, body: String?, retryAfter: String? = null): ApiError {
        val envelope = body?.let {
            try {
                json.decodeFromString(ApiEnvelope.serializer(JsonElement.serializer()), it)
            } catch (_: SerializationException) {
                null
            }
        }
        return ApiError.Http(status, envelope?.code, envelope?.message, envelope?.errors.orEmpty(), retryAfter)
    }
}
