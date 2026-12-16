package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class TokenRefreshCoordinatorTest {
    @Test
    fun concurrentRequestsShareFailureAndInvalidateSessionBeforeLogout() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "old-refresh")
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val refreshCalls = AtomicInteger()
        val coordinator = TokenRefreshCoordinator(store, {
            refreshCalls.incrementAndGet()
            started.complete(Unit)
            finish.await()
            throw ApiException(ApiError.Network("offline"))
        })
        val epoch = coordinator.sessionSnapshot().epoch
        val requests = List(8) { async { coordinator.refreshAfterUnauthorized("old-access", epoch) } }
        started.await()
        var revoked = false
        val logout = async { coordinator.logout { revoked = true } }
        yield()
        finish.complete(Unit)
        assertEquals(List(8) { null }, requests.awaitAll())
        logout.await()
        assertEquals(1, refreshCalls.get())
        assertFalse(revoked)
        assertNull(store.accessToken())
        assertNull(store.refreshToken())
        assertNull(coordinator.sessionSnapshot().accessToken)
    }

    @Test
    fun serverFailureInvalidatesSessionAndOldRequestsCannotAffectNewLogin() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "old-refresh")
        val coordinator = TokenRefreshCoordinator(store) {
            throw ApiException(ApiError.Http(503, "SERVICE_UNAVAILABLE", "retry", emptyList()))
        }
        val epoch = coordinator.sessionSnapshot().epoch
        assertNull(coordinator.refreshAfterUnauthorized("old-access", epoch))
        assertFalse(store.hasSession.value)
        coordinator.saveTokens(ApiTokenPair("new-access", 900, "new-refresh", 3600))
        assertNull(coordinator.refreshAfterUnauthorized("old-access", epoch))
        assertEquals("new-refresh", store.refreshToken())
    }

    @Test
    fun cancelledRefreshPropagatesWithoutInvalidatingSession() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "old-refresh")
        val started = CompletableDeferred<Unit>()
        val coordinator = TokenRefreshCoordinator(store) {
            started.complete(Unit)
            CompletableDeferred<ApiTokenPair>().await()
        }
        val pending = async { coordinator.refreshAfterUnauthorized("old-access") }
        started.await()
        pending.cancel()
        pending.join()
        assertTrue(pending.isCancelled)
        assertEquals("old-refresh", store.refreshToken())
        assertEquals("old-access", coordinator.accessToken())
    }

    @Test
    fun concurrentUnauthorizedCallsRotateTokenOnlyOnce() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "single-use-refresh")
        val refreshCount = AtomicInteger()
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCount.incrementAndGet()
            delay(25)
            ApiTokenPair("new-access", 900, "new-refresh", 3600)
        }
        val requestEpoch = coordinator.sessionSnapshot().epoch

        val rotatedTokens = supervisorScope {
            List(8) { async { coordinator.refreshAfterUnauthorized("old-access", requestEpoch) } }.awaitAll()
        }

        assertEquals(List(8) { "new-access" }, rotatedTokens)
        assertEquals(1, refreshCount.get())
        assertEquals("new-refresh", store.refreshToken())
        assertEquals(requestEpoch, coordinator.sessionSnapshot().epoch)
    }

    @Test
    fun unauthorizedRequestFromPreviousAccountCannotRetryWithCurrentAccountToken() = runBlocking {
        val store = FakeSecureTokenStore("account-a-access", "account-a-refresh")
        val coordinator = TokenRefreshCoordinator(store) {
            error("stale account request must not refresh")
        }
        val accountARequestEpoch = coordinator.sessionSnapshot().epoch

        coordinator.logout { }
        coordinator.saveTokens(ApiTokenPair("account-b-access", 900, "account-b-refresh", 3600))

        assertNull(coordinator.refreshAfterUnauthorized("account-a-access", accountARequestEpoch))
        assertEquals("account-b-access", store.accessToken())
    }

    @Test
    fun logoutClearsLocalSessionBeforeWaitingForRemoteRevoke() = runBlocking {
        val store = FakeSecureTokenStore("account-a-access", "account-a-refresh")
        val coordinator = TokenRefreshCoordinator(store) { error("logout must prevent stale refresh") }
        val accountARequestEpoch = coordinator.sessionSnapshot().epoch
        val revokeStarted = CompletableDeferred<String>()
        val completeRevoke = CompletableDeferred<Unit>()
        val pendingLogout = async {
            coordinator.logout { refreshToken ->
                revokeStarted.complete(refreshToken)
                completeRevoke.await()
            }
        }

        try {
            assertEquals("account-a-refresh", revokeStarted.await())
            assertNull(coordinator.accessToken())
            assertNull(coordinator.sessionSnapshot().accessToken)
            assertNull(store.accessToken())
            assertFalse(store.hasSession.value)
            assertNull(store.refreshToken())
            assertNull(coordinator.refreshAfterUnauthorized("account-a-access", accountARequestEpoch))

            coordinator.saveTokens(ApiTokenPair("account-b-access", 900, "account-b-refresh", 3600))
        } finally {
            completeRevoke.complete(Unit)
        }

        pendingLogout.await()

        assertEquals("account-b-access", coordinator.accessToken())
        assertEquals("account-b-refresh", store.refreshToken())
    }

    @Test
    fun failedRefreshClearsBothTokens() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "single-use-refresh")
        val coordinator = TokenRefreshCoordinator(store) { error("refresh rejected") }

        assertNull(coordinator.refreshAfterUnauthorized("old-access"))
        assertNull(store.accessToken())
        assertNull(store.refreshToken())
    }

    @Test
    fun savesServerTokenExpiryAsAbsoluteEpochMillisForLoginAndRefresh() = runBlocking {
        val now = 1_000_000L
        val store = FakeSecureTokenStore(null, null)
        val coordinator = TokenRefreshCoordinator(store, { ApiTokenPair("rotated-access", 30, "rotated-refresh", 120) }, nowEpochMillis = { now })

        coordinator.saveTokens(ApiTokenPair("login-access", 15, "login-refresh", 60))
        assertEquals(SessionTokens("login-access", now + 15_000, "login-refresh", now + 60_000), store.savedSession)

        coordinator.refreshAfterUnauthorized("login-access")
        assertEquals(SessionTokens("rotated-access", now + 30_000, "rotated-refresh", now + 120_000), store.savedSession)
    }

    @Test
    fun rejectsInvalidTokenLifetimeBeforePersistingCredentials() = runBlocking {
        val store = FakeSecureTokenStore(null, null)
        val coordinator = TokenRefreshCoordinator(store, { error("unused") }, nowEpochMillis = { 1_000L })

        val failure = runCatching { coordinator.saveTokens(ApiTokenPair("access", 0, "refresh", 60)) }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertNull(store.accessToken())
        assertNull(store.refreshToken())
    }

    @Test
    fun explicitSessionExpiryClearsSnapshotAndRejectsPriorRequestEpoch() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "old-refresh")
        val refreshCount = AtomicInteger()
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCount.incrementAndGet()
            error("expired account request must not refresh")
        }
        val previousEpoch = coordinator.sessionSnapshot().epoch

        coordinator.expireSession()

        assertNull(coordinator.sessionSnapshot().accessToken)
        assertEquals(previousEpoch + 1, coordinator.sessionSnapshot().epoch)
        assertNull(coordinator.refreshAfterUnauthorized("old-access", previousEpoch))
        assertEquals(0, refreshCount.get())
        assertNull(store.refreshToken())
    }

    @Test
    fun failedRefreshStillPublishesInactiveSessionWhenPersistenceClearFails() = runBlocking {
        val clearFailure = IllegalStateException("secure store unavailable")
        val store = FakeSecureTokenStore("old-access", "single-use-refresh")
        store.clearFailure = clearFailure
        val coordinator = TokenRefreshCoordinator(store) { error("refresh rejected") }

        val failure = runCatching { coordinator.refreshAfterUnauthorized("old-access") }.exceptionOrNull()

        assertEquals(clearFailure, failure)
        assertNull(coordinator.sessionSnapshot().accessToken)
        assertFalse(store.hasSession.value)
        assertEquals("old-access", store.accessToken())
        assertEquals("single-use-refresh", store.refreshToken())
    }

    @Test
    fun logoutWaitsForRefreshAndRevokesRotatedToken() = runBlocking {
        val store = FakeSecureTokenStore("old-access", "single-use-refresh")
        val refreshStarted = CompletableDeferred<Unit>()
        val completeRefresh = CompletableDeferred<ApiTokenPair>()
        val coordinator = TokenRefreshCoordinator(store) {
            refreshStarted.complete(Unit)
            completeRefresh.await()
        }
        val pendingRefresh = async { coordinator.refreshAfterUnauthorized("old-access") }
        refreshStarted.await()
        var revokedRefreshToken: String? = null
        val pendingLogout = async {
            coordinator.logout { refreshToken -> revokedRefreshToken = refreshToken }
        }

        yield()
        assertFalse(pendingLogout.isCompleted)
        completeRefresh.complete(ApiTokenPair("rotated-access", 900, "rotated-refresh", 3600))
        assertEquals("rotated-access", pendingRefresh.await())
        pendingLogout.await()

        assertEquals("rotated-refresh", revokedRefreshToken)
        assertNull(store.accessToken())
        assertNull(store.refreshToken())
    }

    @Test
    fun failedRemoteLogoutStillClearsLocalTokens() = runBlocking {
        val store = FakeSecureTokenStore("access", "refresh")
        val coordinator = TokenRefreshCoordinator(store) { error("unexpected refresh") }

        runCatching { coordinator.logout { error("logout rejected") } }

        assertNull(store.accessToken())
        assertNull(store.refreshToken())
    }

    @Test
    fun failedLocalClearStillAttemptsRemoteLogoutAndKeepsPublishedSessionCleared() = runBlocking {
        val expectedClearFailure = IllegalStateException("secure store unavailable")
        val store = FakeSecureTokenStore("access", "refresh")
        store.clearFailure = expectedClearFailure
        val coordinator = TokenRefreshCoordinator(store) { error("unexpected refresh") }
        var revokedToken: String? = null

        val failure = runCatching {
            coordinator.logout { revokedToken = it }
        }.exceptionOrNull()

        assertEquals(expectedClearFailure, failure)
        assertEquals("refresh", revokedToken)
        assertNull(coordinator.sessionSnapshot().accessToken)
        assertFalse(store.hasSession.value)
        assertEquals("access", store.accessToken())
        assertEquals("refresh", store.refreshToken())
    }

    @Test
    fun restoreSessionRotatesPersistedRefreshTokenBeforeReturningSuccess() = runBlocking {
        val store = FakeSecureTokenStore("stale-access", "persisted-refresh")
        val coordinator = TokenRefreshCoordinator(store) { refreshToken ->
            assertEquals("persisted-refresh", refreshToken)
            ApiTokenPair("restored-access", 900, "rotated-refresh", 3600)
        }

        assertEquals(true, coordinator.restoreSession())
        assertEquals("restored-access", store.accessToken())
        assertEquals("rotated-refresh", store.refreshToken())
    }

    @Test
    fun restoreSessionFailureClearsPersistedTokenPair() = runBlocking {
        val store = FakeSecureTokenStore("stale-access", "revoked-refresh")
        val coordinator = TokenRefreshCoordinator(store) { error("refresh rejected") }

        assertEquals(false, coordinator.restoreSession())
        assertNull(store.accessToken())
        assertNull(store.refreshToken())
    }

    @Test
    fun restoreSessionWithoutRefreshTokenClearsStaleAccessToken() = runBlocking {
        val store = FakeSecureTokenStore("stale-access", null)
        val refreshCount = AtomicInteger()
        val coordinator = TokenRefreshCoordinator(store) {
            refreshCount.incrementAndGet()
            error("refresh must not be attempted")
        }

        assertEquals(false, coordinator.restoreSession())
        assertEquals(0, refreshCount.get())
        assertNull(store.accessToken())
    }
}

private class FakeSecureTokenStore(
    private var access: String?,
    private var refresh: String?,
) : SecureTokenStore {
    var savedSession: SessionTokens? = null
    var clearFailure: Exception? = null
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
    override fun accessToken() = access
    override suspend fun refreshToken() = refresh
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
        savedSession = tokens
        access = tokens.accessToken
        refresh = tokens.refreshToken
        mutableSessionState.value = true
    }
    override suspend fun clear() {
        clearFailure?.let { throw it }
        access = null
        refresh = null
        mutableSessionState.value = false
    }
}
