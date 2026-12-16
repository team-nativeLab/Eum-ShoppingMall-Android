package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AuthResult
import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AppAuthSessionCoordinationTest {
    @Test
    fun refreshBeforeLogoutRevokesRotatedTokenThroughLegacyUseCase() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote().apply { refreshGate = CompletableDeferred() }
            val auth = coordinatedAuth(remote, store)
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { auth.refreshSession(1L) }
            remote.refreshEntered.await()
            val logout = async(start = CoroutineStart.UNDISPATCHED) { auth.logout() }

            remote.refreshGate!!.complete(Unit)

            assertTrue(refresh.await())
            logout.await()
            assertEquals(listOf("access-1" to "refresh-1"), remote.logouts)
            assertNull(store.accessToken())
        }
    }

    @Test
    fun logoutBeforeRefreshRejectsOldRequest() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote().apply { logoutGate = CompletableDeferred() }
            val auth = coordinatedAuth(remote, store)
            val logout = async(start = CoroutineStart.UNDISPATCHED) { auth.logout() }
            remote.logoutEntered.await()
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { auth.refreshSession(1L) }

            remote.logoutGate!!.complete(Unit)

            logout.await()
            assertFalse(refresh.await())
            assertTrue(remote.refreshes.isEmpty())
            assertNull(store.accessToken())
        }
    }

    @Test
    fun delayedLogoutCompletesBeforeNewLoginAndKeepsNewSession() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote().apply { logoutGate = CompletableDeferred() }
            val auth = coordinatedAuth(remote, store)
            val logout = async(start = CoroutineStart.UNDISPATCHED) { auth.logout() }
            remote.logoutEntered.await()
            val login = async(start = CoroutineStart.UNDISPATCHED) { auth.login("new", charArrayOf('p')) }

            remote.logoutGate!!.complete(Unit)

            logout.await()
            assertEquals(AuthResult.Authenticated, login.await())
            assertEquals("new-access", store.accessToken())
            assertEquals(listOf("access-0" to "refresh-0"), remote.logouts)
        }
    }

    @Test
    fun oldLogoutAndRefreshWaitingForLoginCannotChangeNewSession() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote().apply { loginGate = CompletableDeferred() }
            val auth = coordinatedAuth(remote, store)
            val login = async(start = CoroutineStart.UNDISPATCHED) { auth.login("new", charArrayOf('p')) }
            remote.loginEntered.await()
            val logout = async(start = CoroutineStart.UNDISPATCHED) { auth.logout() }
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { auth.refreshSession(1L) }

            remote.loginGate!!.complete(Unit)

            assertEquals(AuthResult.Authenticated, login.await())
            logout.await()
            assertFalse(refresh.await())
            assertEquals("new-access", store.accessToken())
            assertEquals(listOf("access-0" to "refresh-0"), remote.logouts)
            assertTrue(remote.refreshes.isEmpty())
        }
    }

    @Test
    fun cancelledLogoutWaitingForRefreshStillClearsItsSession() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote().apply { refreshGate = CompletableDeferred() }
            val auth = coordinatedAuth(remote, store)
            val refresh = async(start = CoroutineStart.UNDISPATCHED) { auth.refreshSession(1L) }
            remote.refreshEntered.await()
            val logout = launch(start = CoroutineStart.UNDISPATCHED) { auth.logout() }
            logout.cancel()
            remote.refreshGate!!.complete(Unit)
            refresh.await()
            logout.cancelAndJoin()

            assertEquals(listOf("access-1" to "refresh-1"), remote.logouts)
            assertNull(store.accessToken())
        }
    }

    @Test
    fun withdrawalSuccessAfterNewLoginPreservesNewSessionEvenWhenCancelled() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val remote = CoordinatedAuthRemote()
            val auth = coordinatedAuth(remote, store)
            val entered = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val withdrawal = launch(start = CoroutineStart.UNDISPATCHED) {
                withdrawAndClearSession(store) { generation ->
                    assertEquals(1L, generation)
                    entered.complete(Unit)
                    finish.await()
                }
            }
            entered.await()
            auth.login("new", charArrayOf('p'))
            withdrawal.cancel()
            finish.complete(Unit)
            withdrawal.join()
            assertEquals("new-access", store.accessToken())
        }
    }

    @Test
    fun withdrawalCompletionDoesNotInvalidateNewCoordinatorSession() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val coordinator = TokenRefreshCoordinator(store, { error("unused") })
            val entered = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val withdrawal = async(start = CoroutineStart.UNDISPATCHED) {
                withdrawAndClearSession(
                    store,
                    clear = coordinator::expireSessionIfGenerationMatches,
                    withdraw = {
                        entered.complete(Unit)
                        finish.await()
                    },
                )
            }
            entered.await()
            coordinator.saveTokens(ApiTokenPair("new-access", 60, "new-refresh", 120))
            finish.complete(Unit)
            withdrawal.await()
            assertEquals("new-access", store.accessToken())
            assertEquals("new-access", coordinator.accessToken())
        }
    }

    @Test
    fun cancelledWithdrawalStillClearsOnlyItsSessionOnSuccess() = runBlocking {
        withTimeout(5_000) {
            val store = CoordinatedTokenStore()
            val finish = CompletableDeferred<Unit>()
            val withdrawal = launch(start = CoroutineStart.UNDISPATCHED) {
                withdrawAndClearSession(store) { finish.await() }
            }
            withdrawal.cancel()
            finish.complete(Unit)
            withdrawal.join()
            assertNull(store.accessToken())
        }
    }

    @Test
    fun failedWithdrawalPreservesSession() = runBlocking {
        val store = CoordinatedTokenStore()
        val failure = runCatching { withdrawAndClearSession(store) { throw IOException("failed") } }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertEquals("access-0", store.accessToken())
    }

    @Test
    fun logoutFailureStillClearsLocalSession() = runBlocking {
        val store = CoordinatedTokenStore()
        val remote = CoordinatedAuthRemote().apply { logoutFailure = IOException("timeout") }
        val auth = coordinatedAuth(remote, store)

        assertTrue(runCatching { auth.logout() }.exceptionOrNull() is IOException)
        assertNull(store.accessToken())
    }
}

private fun coordinatedAuth(remote: CoordinatedAuthRemote, store: CoordinatedTokenStore): AppAuthRepositoryImpl {
    val events = SessionExpiredEventBus()
    val coordinator = TokenRefreshCoordinator(store, { refreshToken ->
        val refreshed = remote.refresh(refreshToken)
        ApiTokenPair(
            requireNotNull(refreshed.accessToken),
            requireNotNull(refreshed.expiresIn),
            requireNotNull(refreshed.refreshToken),
            requireNotNull(refreshed.refreshTokenExpiresIn),
        )
    }, events)
    return AppAuthRepositoryImpl(remote, store, events, coordinator)
}

private class CoordinatedTokenStore : SecureTokenStore {
    override val sessionState = MutableStateFlow(true)
    override val hasSession = sessionState
    private var tokens: SessionTokens? = SessionTokens("access-0", 100, "refresh-0", Long.MAX_VALUE)
    private var generation = 1L

    override fun accessToken(): String? = tokens?.accessToken
    override fun accessTokenSnapshot(): AccessTokenSnapshot? = tokens?.let { AccessTokenSnapshot(it.accessToken, generation) }
    override fun hasValidSession(): Boolean = tokens != null
    override suspend fun refreshToken(): String? = tokens?.refreshToken
    override suspend fun saveAccessToken(token: String) = error("unused")

    override suspend fun saveSession(tokens: SessionTokens) {
        this.tokens = tokens
        generation += 1
        sessionState.value = true
    }

    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean {
        if (this.tokens?.refreshToken != expectedRefreshToken) return false
        this.tokens = tokens
        return true
    }

    override suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean {
        if (tokens?.refreshToken != expectedRefreshToken) return false
        clear()
        return true
    }

    override suspend fun takeSessionIfGenerationMatches(generation: Long): SessionTokens? {
        if (this.generation != generation) return null
        val result = tokens ?: return null
        clear()
        return result
    }

    override suspend fun clear() {
        tokens = null
        generation += 1
        sessionState.value = false
    }
}

private class CoordinatedAuthRemote : AppAuthRemoteDataSource {
    var refreshGate: CompletableDeferred<Unit>? = null
    var logoutGate: CompletableDeferred<Unit>? = null
    var loginGate: CompletableDeferred<Unit>? = null
    var logoutFailure: Exception? = null
    val refreshEntered = CompletableDeferred<Unit>()
    val logoutEntered = CompletableDeferred<Unit>()
    val loginEntered = CompletableDeferred<Unit>()
    val refreshes = mutableListOf<String>()
    val logouts = mutableListOf<Pair<String, String>>()

    override suspend fun login(email: String, password: String): ApiAuthResult {
        loginEntered.complete(Unit)
        loginGate?.await()
        return tokens("new-access", "new-refresh")
    }

    override suspend fun refresh(refreshToken: String): ApiAuthResult {
        refreshes += refreshToken
        refreshEntered.complete(Unit)
        refreshGate?.await()
        return tokens("access-1", "refresh-1")
    }

    override suspend fun logout(accessToken: String, refreshToken: String) {
        logouts += accessToken to refreshToken
        logoutEntered.complete(Unit)
        logoutGate?.await()
        logoutFailure?.let { throw it }
    }

    override suspend fun socialLogin(provider: String, token: String): ApiAuthResult = error("unused")
    override suspend fun socialSignup(request: ApiSocialSignupRequest): ApiAuthResult = error("unused")

    private fun tokens(access: String, refresh: String) = ApiAuthResult(
        accessToken = access,
        expiresIn = 60,
        refreshToken = refresh,
        refreshTokenExpiresIn = 120,
    )
}
