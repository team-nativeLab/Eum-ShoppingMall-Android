package com.nativelap.eumshoppingmall.core.data.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
import com.nativelap.eumshoppingmall.core.domain.auth.AuthFailure
import com.nativelap.eumshoppingmall.core.network.ApiEnvelope
import com.nativelap.eumshoppingmall.core.network.ApiErrorParser
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiFindEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiPasswordResetConfirmRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiRefreshRequest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Response
import java.lang.reflect.Proxy

class AuthRemoteDataSourceTest {
    @Test
    fun findEmailRejectsNonNullDataBecauseEndpointIsVoid() {
        val source = createDataSource(
            "findEmail",
            Response.success(ApiEnvelope(success = true, data = "private@example.com")),
        )

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking { source.findEmail(ApiFindEmailRequest(name = "User", phone = "01012345678")) }
        }
        assertEquals(AuthError.InvalidResponse, failure.error)
    }

    @Test
    fun findEmailAcceptsNullData() = runBlocking {
        val source = createDataSource("findEmail", Response.success(ApiEnvelope<String?>(success = true, data = null)))

        val result: Unit = source.findEmail(ApiFindEmailRequest(name = "User", phone = "01012345678"))

        assertEquals(Unit, result)
    }

    @Test
    fun findEmailPreservesRejectedEnvelopeErrors() {
        val source = createDataSource(
            "findEmail",
            Response.success(ApiEnvelope<String?>(success = false, code = "INVALID_INPUT")),
        )

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking {
                source.findEmail(ApiFindEmailRequest(name = "User", phone = "invalid"))
            }
        }

        assertEquals(AuthError.InvalidInput, failure.error)
    }

    @Test
    fun passwordResetRequestMapsRateLimitCode() {
        val source = createDataSource(
            "requestPasswordReset",
            Response.success(ApiEnvelope<String?>(success = false, code = "TOO_MANY_REQUESTS")),
        )

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking { source.requestPasswordReset(ApiEmailRequest("user@example.com")) }
        }

        assertEquals(AuthError.TooManyRequests, failure.error)
    }

    @Test
    fun passwordResetRequestEnforcesVoidResponseContract() = runBlocking {
        createDataSource(
            "requestPasswordReset",
            Response.success(ApiEnvelope<String?>(success = true, data = null)),
        ).requestPasswordReset(ApiEmailRequest("user@example.com"))

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking {
                createDataSource(
                    "requestPasswordReset",
                    Response.success(ApiEnvelope(success = true, data = "unexpected")),
                ).requestPasswordReset(ApiEmailRequest("user@example.com"))
            }
        }

        assertEquals(AuthError.InvalidResponse, failure.error)
    }

    @Test
    fun confirmPasswordResetAcceptsNullAndRejectsStringData() {
        val request = ApiPasswordResetConfirmRequest(email = "user@example.com", code = "123456", newPassword = "password")

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking { createDataSource("confirmPasswordReset", Response.success(ApiEnvelope(success = true, data = "unexpected"))).confirmPasswordReset(request) }
        }
        assertEquals(AuthError.InvalidResponse, failure.error)
        runBlocking {
            createDataSource("confirmPasswordReset", Response.success(ApiEnvelope<String?>(success = true, data = null)))
                .confirmPasswordReset(request)
        }
    }

    @Test
    fun confirmPasswordResetNormalizesSerializationFailures() {
        val request = ApiPasswordResetConfirmRequest(email = "user@example.com", code = "123456", newPassword = "password")
        val serializationFailure = assertThrows(AuthFailure::class.java) {
            runBlocking {
                createDataSource("confirmPasswordReset", failure = SerializationException("invalid payload"))
                    .confirmPasswordReset(request)
            }
        }
        assertEquals(AuthError.InvalidResponse, serializationFailure.error)
    }

    @Test
    fun logoutAcceptsNullAndRejectsStringData() {
        val request = ApiRefreshRequest(refreshToken = "refresh")

        val failure = assertThrows(AuthFailure::class.java) {
            runBlocking { createDataSource("logout", Response.success(ApiEnvelope(success = true, data = "unexpected"))).logout(request, "access") }
        }
        assertEquals(AuthError.InvalidResponse, failure.error)
        runBlocking {
            createDataSource("logout", Response.success(ApiEnvelope<String?>(success = true, data = null)))
                .logout(request, "access")
        }
    }

    @Test
    fun logoutNormalizesSerializationFailures() {
        val request = ApiRefreshRequest(refreshToken = "refresh")
        val serializationFailure = assertThrows(AuthFailure::class.java) {
            runBlocking {
                createDataSource("logout", failure = SerializationException("invalid payload")).logout(request, "access")
            }
        }
        assertEquals(AuthError.InvalidResponse, serializationFailure.error)
    }

    @Test
    fun findEmailNormalizesSerializationFailures() {
        val request = ApiFindEmailRequest(name = "User", phone = "01012345678")
        val serializationFailure = assertThrows(AuthFailure::class.java) {
            runBlocking {
                createDataSource("findEmail", failure = SerializationException("invalid payload")).findEmail(request)
            }
        }
        assertEquals(AuthError.InvalidResponse, serializationFailure.error)
    }

    private fun createDataSource(
        expectedMethodName: String,
        response: Response<ApiEnvelope<String?>>? = null,
        failure: Exception? = null,
    ): AuthRemoteDataSourceImpl {
        val service = Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java),
        ) { _, method, _ ->
            check(method.name == expectedMethodName) { "Unexpected API call: ${method.name}" }
            failure?.let { throw it }
            requireNotNull(response)
        } as ApiService
        val executor = ApiExecutor(ApiErrorParser(Json { ignoreUnknownKeys = true }))
        return AuthRemoteDataSourceImpl(service, service, executor)
    }
}
