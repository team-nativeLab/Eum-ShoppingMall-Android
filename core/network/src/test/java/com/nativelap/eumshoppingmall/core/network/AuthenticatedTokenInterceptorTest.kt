package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.session.SessionTokenProvider
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthenticatedTokenInterceptorTest {
    @Test
    fun allowedHttpsOriginReceivesProviderToken() {
        var providerCalls = 0
        val provider = SessionTokenProvider {
            providerCalls += 1
            "session-token"
        }

        val result = executeWithStubbedNetwork(
            requestUrl = "https://eum.https.gsmsv.site:443/api/v1/orders",
            existingAuthorization = null,
            tokenProvider = provider,
        )

        assertEquals("Bearer session-token", result.authorization)
        assertEquals(1, providerCalls)
    }

    @Test
    fun configuredReleaseOriginReceivesProviderToken() {
        val result = executeWithStubbedNetwork(
            configuredOrigin = "https://release-api.example.invalid/",
            requestUrl = "https://release-api.example.invalid/api/v1/account",
            existingAuthorization = null,
            tokenProvider = SessionTokenProvider { "session-token" },
        )

        assertEquals("Bearer session-token", result.authorization)
    }

    @Test
    fun allowedOriginCapturesSessionEpochAsRequestTag() {
        val provider = object : SessionTokenSnapshotProvider {
            override fun accessToken() = "session-token"
            override fun sessionSnapshot() = SessionTokenSnapshot("session-token", 42)
        }

        val observedRequest = executeWithStubbedNetwork(
            requestUrl = "https://eum.https.gsmsv.site:443/api/v1/orders",
            existingAuthorization = null,
            tokenProvider = provider,
        )

        assertEquals("Bearer session-token", observedRequest.authorization)
        assertEquals(RequestSessionEpoch(42), observedRequest.sessionEpoch)
    }

    @Test
    fun invalidSchemeDoesNotReadTokenAndRemovesExistingAuthorization() {
        assertRejectedRequest("http://eum.https.gsmsv.site/api/v1/orders")
    }

    @Test
    fun invalidHostDoesNotReadTokenAndRemovesExistingAuthorization() {
        assertRejectedRequest("https://attacker.example/api/v1/orders")
    }

    @Test
    fun invalidPortDoesNotReadTokenAndRemovesExistingAuthorization() {
        assertRejectedRequest("https://eum.https.gsmsv.site:8443/api/v1/orders")
    }

    private fun assertRejectedRequest(requestUrl: String) {
        var providerCalls = 0
        val provider = SessionTokenProvider {
            providerCalls += 1
            "session-token"
        }

        val result = executeWithStubbedNetwork(
            requestUrl = requestUrl,
            existingAuthorization = "Bearer stale-token",
            tokenProvider = provider,
        )

        assertNull(result.authorization)
        assertEquals(0, providerCalls)
    }

    private fun executeWithStubbedNetwork(
        configuredOrigin: String = "https://eum.https.gsmsv.site/",
        requestUrl: String,
        existingAuthorization: String?,
        tokenProvider: SessionTokenProvider,
    ): ObservedRequest {
        var observedRequest: Request? = null
        val responseStub = Interceptor { chain ->
            observedRequest = chain.request()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("stubbed".toResponseBody("text/plain".toMediaType()))
                .build()
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AuthenticatedTokenInterceptor(
                    configuredOrigin = configuredOrigin.toHttpUrl(),
                    tokenProvider = tokenProvider,
                ),
            )
            .addInterceptor(responseStub)
            .build()
        val requestBuilder = Request.Builder().url(requestUrl)
        existingAuthorization?.let { requestBuilder.header("Authorization", it) }

        client.newCall(requestBuilder.build()).execute().use { response ->
            assertEquals(200, response.code)
        }

        val request = requireNotNull(observedRequest)
        return ObservedRequest(
            authorization = request.header("Authorization"),
            sessionEpoch = request.tag(RequestSessionEpoch::class.java),
        )
    }

    private data class ObservedRequest(
        val authorization: String?,
        val sessionEpoch: RequestSessionEpoch?,
    )
}
