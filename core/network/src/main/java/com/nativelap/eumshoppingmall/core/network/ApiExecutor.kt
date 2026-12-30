package com.nativelap.eumshoppingmall.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import retrofit2.Response
import java.io.IOException

class ApiExecutor(private val errorParser: ApiErrorParser) {
    suspend fun executeUnit(request: suspend () -> Response<ApiEnvelope<JsonElement>>) = executeVoid(request)
    suspend fun <T : Any> execute(request: suspend () -> Response<ApiEnvelope<T>>): T {
        val response = executeResponse(request)
        val envelope = response.body()
            ?: throw ApiException(ApiError.InvalidResponse(response.code(), "Response body was empty"))
        validateSuccess(response, envelope)
        return envelope.data
            ?: throw ApiException(ApiError.InvalidResponse(response.code(), "Response data was empty"))
    }

    private suspend fun <T> executeResponse(request: suspend () -> Response<ApiEnvelope<T>>): Response<ApiEnvelope<T>> {
        val response = try {
            request()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (io: IOException) {
            throw ApiException(ApiError.Network(io.message))
        } catch (serialization: SerializationException) {
            throw ApiException(ApiError.InvalidResponse(null, serialization.message))
        }
        if (!response.isSuccessful) {
            val error = try {
                errorParser.fromHttpError(response.code(), response.errorBody()?.string(), response.headers()[RETRY_AFTER_HEADER])
            } catch (io: IOException) {
                ApiError.Network(io.message, response.headers()[RETRY_AFTER_HEADER])
            }
            throw ApiException(error)
        }
        return response
    }

    private fun <T> validateSuccess(response: Response<ApiEnvelope<T>>, envelope: ApiEnvelope<T>) {
        if (envelope.success != true) {
            throw ApiException(
                ApiError.Rejected(
                    httpStatus = response.code(),
                    code = envelope.code,
                    message = envelope.message,
                    fieldErrors = envelope.errors.orEmpty(),
                    retryAfter = response.headers()[RETRY_AFTER_HEADER],
                ),
            )
        }
    }

    suspend fun <T> executeVoid(request: suspend () -> Response<ApiEnvelope<T>>) {
        val response = try {
            request()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (io: IOException) {
            throw ApiException(ApiError.Network(io.message))
        } catch (serialization: SerializationException) {
            throw ApiException(ApiError.InvalidResponse(null, serialization.message))
        }
        if (!response.isSuccessful) {
            val error = try {
                errorParser.fromHttpError(response.code(), response.errorBody()?.string(), response.headers()[RETRY_AFTER_HEADER])
            } catch (io: IOException) {
                ApiError.Network(io.message, response.headers()[RETRY_AFTER_HEADER])
            }
            throw ApiException(error)
        }
        val envelope = response.body()
            ?: throw ApiException(ApiError.InvalidResponse(response.code(), "Response body was empty"))
        if (envelope.success != true) {
            throw ApiException(
                ApiError.Rejected(
                    httpStatus = response.code(),
                    code = envelope.code,
                    message = envelope.message,
                    fieldErrors = envelope.errors.orEmpty(),
                    retryAfter = response.headers()[RETRY_AFTER_HEADER],
                ),
            )
        }
        if (envelope.data != null && envelope.data != JsonNull) {
            throw ApiException(ApiError.InvalidResponse(response.code(), "Void response contained data"))
        }
    }
}

private const val RETRY_AFTER_HEADER = "Retry-After"
