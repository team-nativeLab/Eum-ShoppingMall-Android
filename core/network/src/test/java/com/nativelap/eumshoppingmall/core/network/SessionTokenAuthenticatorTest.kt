package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SessionTokenAuthenticatorTest {
    @Test
    fun refreshesOnceAndStopsAfterRetryLimit() {
        val store = FakeAuthenticatorTokenStore("expired-token", "single-use-refresh")
        var refreshCalls = 0
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCalls += 1
            ApiTokenPair("rotated-token", 900, "rotated-refresh", 3600)
        }
        val authenticator = SessionAuthenticator(coordinator)
        val firstUnauthorizedResponse = unauthorizedResponse(
            accessToken = "expired-token",
            sessionEpoch = coordinator.sessionSnapshot().epoch,
        )

        val retryRequest = authenticator.authenticate(null, firstUnauthorizedResponse)

        assertEquals("Bearer rotated-token", retryRequest?.header("Authorization"))
        assertEquals(1, refreshCalls)
        assertEquals("rotated-refresh", store.persistedRefreshToken)

        val repeatedUnauthorizedResponse = unauthorizedResponse(
            accessToken = "rotated-token",
            sessionEpoch = coordinator.sessionSnapshot().epoch,
            priorResponse = firstUnauthorizedResponse,
        )

        assertNull(authenticator.authenticate(null, repeatedUnauthorizedResponse))
        assertEquals(1, refreshCalls)
    }

    @Test
    fun doesNotRefreshWhenPriorUnauthorizedRetryAlreadyReachedLimit() {
        val store = FakeAuthenticatorTokenStore("expired-token", "single-use-refresh")
        var refreshCalls = 0
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCalls += 1
            ApiTokenPair("rotated-token", 900, "rotated-refresh", 3600)
        }
        val authenticator = SessionAuthenticator(coordinator)
        val priorResponse = unauthorizedResponse(
            accessToken = "expired-token",
            sessionEpoch = coordinator.sessionSnapshot().epoch,
        )
        val responseAtRetryLimit = unauthorizedResponse(
            accessToken = "expired-token",
            sessionEpoch = coordinator.sessionSnapshot().epoch,
            priorResponse = priorResponse,
        )

        assertNull(authenticator.authenticate(null, responseAtRetryLimit))
        assertEquals(0, refreshCalls)
    }

    @Test
    fun doesNotRefreshUnauthorizedRequestWithoutSessionEpoch() {
        val store = FakeAuthenticatorTokenStore("expired-token", "single-use-refresh")
        var refreshCalls = 0
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCalls += 1
            ApiTokenPair("rotated-token", 900, "rotated-refresh", 3600)
        }
        val authenticator = SessionAuthenticator(coordinator)

        assertNull(
            authenticator.authenticate(
                null,
                unauthorizedResponse(accessToken = "expired-token", sessionEpoch = null),
            ),
        )
        assertEquals(0, refreshCalls)
        assertEquals("single-use-refresh", store.persistedRefreshToken)
    }

    @Test
    fun failedRefreshClearsSessionAndDoesNotRetry() {
        val store = FakeAuthenticatorTokenStore("expired-token", "revoked-refresh")
        var refreshCalls = 0
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCalls += 1
            error("refresh rejected")
        }
        val authenticator = SessionAuthenticator(coordinator)

        val retryRequest = authenticator.authenticate(
            null,
            unauthorizedResponse(
                accessToken = "expired-token",
                sessionEpoch = coordinator.sessionSnapshot().epoch,
            ),
        )

        assertNull(retryRequest)
        assertEquals(1, refreshCalls)
        assertNull(store.accessToken())
        assertNull(store.persistedRefreshToken)
        assertFalse(store.hasSession.value)
        assertNull(coordinator.sessionSnapshot().accessToken)
    }

    @Test
    fun failedRemoteLogoutStillClearsLocalSession() = runBlocking {
        val store = FakeAuthenticatorTokenStore("access-token", "refresh-token")
        val coordinator = TokenRefreshCoordinator(store) { error("logout must not refresh") }

        val failure = runCatching {
            coordinator.logout { error("remote revoke rejected") }
        }.exceptionOrNull()

        assertEquals("remote revoke rejected", failure?.message)
        assertNull(store.accessToken())
        assertNull(store.persistedRefreshToken)
        assertFalse(store.hasSession.value)
        assertNull(coordinator.sessionSnapshot().accessToken)
    }

    private fun unauthorizedResponse(
        accessToken: String,
        sessionEpoch: Long?,
        priorResponse: Response? = null,
    ): Response {
        val requestBuilder = Request.Builder()
            .url("https://eum.https.gsmsv.site/api/v1/orders")
            .header("Authorization", "Bearer $accessToken")
        sessionEpoch?.let { requestBuilder.tag(RequestSessionEpoch::class.java, RequestSessionEpoch(it)) }
        val request = requestBuilder.build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .priorResponse(priorResponse)
            .build()
    }
}

private class FakeAuthenticatorTokenStore(
    private var access: String?,
    private var refresh: String?,
) : SecureTokenStore {
    private val mutableSessionState = MutableStateFlow(access != null)
    override val hasSession: StateFlow<Boolean> = mutableSessionState

    override fun publishSessionState(isActive: Boolean) {
        mutableSessionState.value = isActive
    }

    override fun hasValidSession(): Boolean = refresh != null

    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean {
        if (refresh != expectedRefreshToken) return false
        saveSession(tokens)
        return true
    }

    override suspend fun takeSessionIfGenerationMatches(generation: Long): SessionTokens? {
        if (accessTokenSnapshot()?.generation != generation) return null
        val tokens = SessionTokens(accessToken() ?: return null, Long.MAX_VALUE, refreshToken() ?: return null, Long.MAX_VALUE)
        clear()
        return tokens
    }
    override suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean {
        if (refresh != expectedRefreshToken) return false
        clear()
        return true
    }

    override fun accessToken(): String? = access

    override suspend fun refreshToken(): String? = refresh

    val persistedRefreshToken: String?
        get() = refresh

    override suspend fun saveAccessToken(token: String) {
        access = token
        mutableSessionState.value = true
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
        mutableSessionState.value = true
    }

    override suspend fun saveSession(tokens: SessionTokens) {
        access = tokens.accessToken
        refresh = tokens.refreshToken
        mutableSessionState.value = true
    }

    override suspend fun clear() {
        access = null
        refresh = null
        mutableSessionState.value = false
    }
}
