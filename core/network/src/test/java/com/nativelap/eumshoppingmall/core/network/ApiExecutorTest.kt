package com.nativelap.eumshoppingmall.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Response

class ApiExecutorTest {
    private val executor = ApiExecutor(ApiErrorParser(Json { ignoreUnknownKeys = true }))

    @Test
    fun voidSuccessEnvelopeAcceptsNullData() = runBlocking {
        executor.executeVoid { Response.success(ApiEnvelope(success = true, data = null)) }
    }

    @Test
    fun voidSuccessEnvelopeRejectsNonNullData() {
        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeVoid { Response.success(ApiEnvelope(success = true, data = "unexpected")) }
            }
        }

        assertEquals(ApiError.InvalidResponse(200, "Void response contained data"), exception.error)
    }

    @Test
    fun voidResponseNormalizesIoAndSerializationFailures() {
        val ioException = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeVoid<String> { throw java.io.IOException("offline") }
            }
        }
        assertEquals(ApiError.Network("offline"), ioException.error)

        val serializationException = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeVoid<String> {
                    throw kotlinx.serialization.SerializationException("invalid payload")
                }
            }
        }
        assertEquals(ApiError.InvalidResponse(null, "invalid payload"), serializationException.error)
    }

    @Test
    fun voidResponsePreservesHttpAndEnvelopeFailures() {
        val httpError = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeVoid<String> {
                    Response.error(
                        503,
                        """{"success":false,"code":"SERVICE_UNAVAILABLE"}"""
                            .toResponseBody("application/json".toMediaType()),
                    )
                }
            }
        }
        assertEquals(ApiError.Http(503, "SERVICE_UNAVAILABLE", null, emptyList()), httpError.error)

        val rejectedEnvelope = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeVoid<String?> {
                    Response.success(ApiEnvelope(success = false, code = "INVALID_INPUT"))
                }
            }
        }
        assertEquals(ApiError.Rejected(200, "INVALID_INPUT", null, emptyList()), rejectedEnvelope.error)
    }

    @Test
    fun successEnvelopeReturnsDataWithOptionalFields() = runBlocking {
        val result = executor.execute {
            Response.success(ApiEnvelope(success = true, data = ApiAppConfig(minVersion = "1.0")))
        }

        assertEquals("1.0", result.minVersion)
        assertNull(result.latestVersion)
        assertNull(result.maintenance)
    }

    @Test
    fun unitSuccessAcceptsNullData() = runBlocking {
        executor.executeUnit {
            Response.success(ApiEnvelope<kotlinx.serialization.json.JsonElement>(success = true, data = null))
        }
    }

    @Test
    fun unitRejectedEnvelopeStillPreservesApiError() {
        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.executeUnit {
                    Response.success(ApiEnvelope<kotlinx.serialization.json.JsonElement>(success = false, code = "DELETE_REJECTED"))
                }
            }
        }
        assertEquals("DELETE_REJECTED", exception.error.code)
    }

    @Test
    fun successfulHttpWithRejectedEnvelopePreservesApiCode() {
        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.execute<ApiAppConfig> {
                    Response.success(ApiEnvelope(success = false, code = "CONFIG_REJECTED", message = "Unavailable"))
                }
            }
        }

        assertEquals(ApiError.Rejected(200, "CONFIG_REJECTED", "Unavailable", emptyList()), exception.error)
    }

    @Test
    fun httpErrorPreservesStatusAndEnvelopeCode() {
        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.execute<ApiAppConfig> {
                    Response.error(
                        503,
                        """{"success":false,"code":"MAINTENANCE","message":"Please retry"}"""
                            .toResponseBody("application/json".toMediaType()),
                    )
                }
            }
        }

        assertEquals(ApiError.Http(503, "MAINTENANCE", "Please retry", emptyList()), exception.error)
    }

    @Test
    fun httpErrorPreservesRetryAfterHeaderAlongsideBodyError() {
        val errorBody = """{"success":false,"code":"LOGIN_LOCKED"}"""
            .toResponseBody("application/json".toMediaType())
        val rawResponse = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://eum.https.gsmsv.site/api/v1/app/auth/login").build())
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .headers(Headers.headersOf("Retry-After", "600"))
            .body(errorBody)
            .build()

        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.execute<ApiAppConfig> { Response.error(errorBody, rawResponse) }
            }
        }

        assertEquals(ApiError.Http(429, "LOGIN_LOCKED", null, emptyList(), "600"), exception.error)
    }

    @Test
    fun rejectedSuccessEnvelopePreservesRetryAfterHeader() {
        val rawResponse = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://eum.https.gsmsv.site/api/v1/app/auth/login").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .headers(Headers.headersOf("Retry-After", "120"))
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
        val exception = assertThrows(ApiException::class.java) {
            runBlocking {
                executor.execute<ApiAppConfig> {
                    Response.success(ApiEnvelope(success = false, code = "RATE_LIMITED"), rawResponse)
                }
            }
        }

        assertEquals(ApiError.Rejected(200, "RATE_LIMITED", null, emptyList(), "120"), exception.error)
    }

    @Test
    fun cancellationIsRethrownUnchanged() {
        val cancellation = CancellationException("caller cancelled")
        val thrown = assertThrows(CancellationException::class.java) {
            runBlocking { executor.execute<ApiAppConfig> { throw cancellation } }
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun authenticatedTokenOriginRequiresExactHttpsOrigin() {
        val configuredOrigin = "https://eum.https.gsmsv.site/".toHttpUrl()

        assertEquals(
            true,
            NetworkClients.isAllowedTokenOrigin(
                configuredOrigin,
                "https://eum.https.gsmsv.site:443/api/v1/orders".toHttpUrl(),
            ),
        )
        assertEquals(
            false,
            NetworkClients.isAllowedTokenOrigin(configuredOrigin, "https://attacker.example/api".toHttpUrl()),
        )
        assertEquals(
            false,
            NetworkClients.isAllowedTokenOrigin(configuredOrigin, "http://eum.https.gsmsv.site/api".toHttpUrl()),
        )
    }

    @Test
    fun authenticatedClientRejectsBlankHostBeforeTokenCanBeAttached() {
        assertThrows(IllegalArgumentException::class.java) {
            NetworkClients.authenticatedOkHttp(
                baseUrl = "https:///",
                tokenProvider = { "secret" },
                connectTimeoutMillis = 10_000,
                readTimeoutMillis = 15_000,
                writeTimeoutMillis = 15_000,
            )
        }
    }
}
