package com.nativelap.eumshoppingmall.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import retrofit2.Response
import java.io.IOException

class ApiExecutor(private val errorParser: ApiErrorParser) {
    suspend fun executeUnit(request: suspend () -> Response<ApiEnvelope<JsonElement>>) {
        val response = executeResponse(request)
        val envelope = response.body()
            ?: throw ApiException(ApiError.InvalidResponse(response.code(), "Response body was empty"))
        validateSuccess(response, envelope)
    }

    suspend fun executeVoid(request: suspend () -> Response<ApiEnvelope<JsonElement>>) {
        val response = executeResponse(request)
        val envelope = response.body()
            ?: throw ApiException(ApiError.InvalidResponse(response.code(), "Response body was empty"))
        validateSuccess(response, envelope)
        if (envelope.data != null && envelope.data != JsonNull) {
            throw ApiException(ApiError.InvalidResponse(response.code(), "Expected an empty response"))
        }
    }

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
                errorParser.fromHttpError(response.code(), response.errorBody()?.string())
            } catch (io: IOException) {
                ApiError.Network(io.message)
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
                ),
            )
        }
    }
}
