package com.nativelap.eumshoppingmall.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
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
