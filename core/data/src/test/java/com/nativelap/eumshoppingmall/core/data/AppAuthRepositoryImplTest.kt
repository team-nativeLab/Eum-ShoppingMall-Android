package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEvent
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AppAuthRepositoryImplTest {
    @Test
    fun missingRefreshTokenClearsSessionAndEmitsExpiration() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore().apply { refreshTokenValue = null }
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(1_000) { events.events.first() } }
        val repository = AppAuthRepositoryImpl(FailingAppAuthRemoteDataSource(IllegalStateException("unused")), tokenStore, events)

        assertFalse(repository.refreshSession())
        assertEquals(SessionExpiredEvent(1L), event.await())
        assertEquals(1, tokenStore.clearCalls)
        assertEquals(0, tokenStore.conditionalClearCalls)
    }

    @Test
    fun nonAuthenticatedRefreshResponseConditionallyClearsSessionAndEmitsExpiration() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore()
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(1_000) { events.events.first() } }
        val repository = AppAuthRepositoryImpl(SignupRequiredRefreshRemoteDataSource(), tokenStore, events)

        assertFalse(repository.refreshSession())
        assertEquals(SessionExpiredEvent(1L), event.await())
        assertEquals(listOf("refresh-token"), tokenStore.conditionallyClearedTokens)
        assertEquals(0, tokenStore.clearCalls)
    }

    @Test
    fun networkRefreshFailureClearsSessionAndEmitsExpiration() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore()
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(1_000) { events.events.first() } }
        val repository = AppAuthRepositoryImpl(FailingAppAuthRemoteDataSource(ApiException(ApiError.Network("offline"))), tokenStore, events)

        assertFalse(repository.refreshSession())
        assertEquals(1, tokenStore.conditionalClearCalls)
        assertEquals(0, tokenStore.clearCalls)
        assertEquals(SessionExpiredEvent(1L), event.await())
    }

    @Test
    fun serverRefreshFailureClearsSessionAndEmitsExpiration() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore()
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(1_000) { events.events.first() } }
        val failure = ApiException(ApiError.Http(503, "SERVICE_UNAVAILABLE", "retry", emptyList()))
        val repository = AppAuthRepositoryImpl(FailingAppAuthRemoteDataSource(failure), tokenStore, events)

        assertFalse(repository.refreshSession())
        assertEquals(1, tokenStore.conditionalClearCalls)
        assertEquals(0, tokenStore.clearCalls)
        assertEquals(SessionExpiredEvent(1L), event.await())
    }

    @Test
    fun invalidRefreshCredentialsConditionallyClearSessionAndEmitExpiration() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore()
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(1_000) { events.events.first() } }
        val repository = AppAuthRepositoryImpl(
            FailingAppAuthRemoteDataSource(ApiException(ApiError.Http(401, "TOKEN_EXPIRED", "expired", emptyList()))),
            tokenStore,
            events,
        )

        assertFalse(repository.refreshSession())
        assertEquals(SessionExpiredEvent(1L), event.await())
        assertEquals(listOf("refresh-token"), tokenStore.conditionallyClearedTokens)
        assertEquals(0, tokenStore.clearCalls)
    }

    @Test
    fun invalidRefreshCredentialsDoNotEmitWhenSessionWasAlreadyReplaced() = runBlocking {
        val tokenStore = AuthTestSecureTokenStore().apply { conditionalClearResult = false }
        val events = SessionExpiredEventBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { withTimeoutOrNull(100) { events.events.first() } }
        val repository = AppAuthRepositoryImpl(
            FailingAppAuthRemoteDataSource(ApiException(ApiError.Http(401, "TOKEN_EXPIRED", "expired", emptyList()))),
            tokenStore,
            events,
        )

        assertFalse(repository.refreshSession())
        assertNull(event.await())
        assertEquals(listOf("refresh-token"), tokenStore.conditionallyClearedTokens)
        assertEquals(0, tokenStore.clearCalls)
    }
}

private class FailingAppAuthRemoteDataSource(private val failure: Exception) : AppAuthRemoteDataSource {
    override suspend fun login(email: String, password: String): ApiAuthResult = throw failure
    override suspend fun refresh(refreshToken: String): ApiAuthResult = throw failure
    override suspend fun logout(accessToken: String, refreshToken: String) = throw failure
    override suspend fun socialLogin(provider: String, token: String): ApiAuthResult = throw failure
    override suspend fun socialSignup(request: com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest): ApiAuthResult = throw failure
}

private class SignupRequiredRefreshRemoteDataSource : AppAuthRemoteDataSource {
    override suspend fun login(email: String, password: String): ApiAuthResult = error("unused")
    override suspend fun refresh(refreshToken: String): ApiAuthResult = ApiAuthResult(signupRequired = true, signupToken = "signup-token")
    override suspend fun logout(accessToken: String, refreshToken: String): Unit = error("unused")
    override suspend fun socialLogin(provider: String, token: String): ApiAuthResult = error("unused")
    override suspend fun socialSignup(request: com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest): ApiAuthResult = error("unused")
}

private class AuthTestSecureTokenStore : SecureTokenStore {
    override val hasSession = MutableStateFlow(true)
    val conditionallyClearedTokens = mutableListOf<String>()
    var clearCalls = 0
    var conditionalClearResult = true
    var refreshTokenValue: String? = "refresh-token"
    val conditionalClearCalls: Int get() = conditionallyClearedTokens.size

    override fun accessToken(): String = "access-token"
    override fun accessTokenSnapshot(): AccessTokenSnapshot = AccessTokenSnapshot("access-token", 1L)
    override fun hasValidSession(): Boolean = true
    override suspend fun refreshToken(): String? = refreshTokenValue
    override suspend fun saveAccessToken(token: String) = Unit
    override suspend fun saveSession(tokens: SessionTokens) = Unit
    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean = true
    override suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean {
        conditionallyClearedTokens += expectedRefreshToken
        return conditionalClearResult
    }
    override suspend fun takeSessionIfGenerationMatches(generation: Long): SessionTokens? = error("unused")
    override suspend fun clear() {
        clearCalls += 1
    }
}

private fun AppAuthRepositoryImpl(
    remote: AppAuthRemoteDataSource,
    store: SecureTokenStore,
    events: SessionExpiredEventBus,
): com.nativelap.eumshoppingmall.core.data.AppAuthRepositoryImpl {
    val coordinator = TokenRefreshCoordinator(store, { refreshToken ->
        val response = remote.refresh(refreshToken)
        if (response.signupRequired) throw ApiException(ApiError.Http(401, "TOKEN_EXPIRED", "expired", emptyList()))
        ApiTokenPair(
            requireNotNull(response.accessToken),
            requireNotNull(response.expiresIn),
            requireNotNull(response.refreshToken),
            requireNotNull(response.refreshTokenExpiresIn),
        )
    }, events)
    return com.nativelap.eumshoppingmall.core.data.AppAuthRepositoryImpl(remote, store, events, coordinator)
}
