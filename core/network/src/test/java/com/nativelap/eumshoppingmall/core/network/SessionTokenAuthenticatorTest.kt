package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.session.SessionRefreshHandler
import com.nativelap.eumshoppingmall.core.session.SessionTokenProvider
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionTokenAuthenticatorTest {
    @Test
    fun refreshesOnceAndStopsAfterRetryLimit() {
        var refreshCalls = 0
        val authenticator = SessionTokenAuthenticator(
            tokenProvider = SessionTokenProvider { "expired-token" },
            refreshHandler = SessionRefreshHandler {
                refreshCalls += 1
                true
            },
        )
        val firstUnauthorizedResponse = unauthorizedResponse()

        val retryRequest = authenticator.authenticate(null, firstUnauthorizedResponse)

        assertEquals("Bearer expired-token", retryRequest?.header("Authorization"))
        assertEquals(1, refreshCalls)

        val repeatedUnauthorizedResponse = unauthorizedResponse(firstUnauthorizedResponse)

        assertNull(authenticator.authenticate(null, repeatedUnauthorizedResponse))
        assertEquals(1, refreshCalls)
    }

    @Test
    fun doesNotRefreshWhenPriorUnauthorizedRetryAlreadyReachedLimit() {
        var refreshCalls = 0
        val authenticator = SessionTokenAuthenticator(
            tokenProvider = SessionTokenProvider { "expired-token" },
            refreshHandler = SessionRefreshHandler {
                refreshCalls += 1
                true
            },
        )
        val priorResponse = unauthorizedResponse()
        val responseAtRetryLimit = unauthorizedResponse(priorResponse)

        assertNull(authenticator.authenticate(null, responseAtRetryLimit))
        assertEquals(0, refreshCalls)
    }

    private fun unauthorizedResponse(priorResponse: Response? = null): Response {
        val request = Request.Builder()
            .url("https://eum.https.gsmsv.site/api/v1/orders")
            .header("Authorization", "Bearer expired-token")
            .tag(AuthenticatedSessionTag::class.java, AuthenticatedSessionTag(0L))
            .build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .priorResponse(priorResponse)
            .build()
    }
}
