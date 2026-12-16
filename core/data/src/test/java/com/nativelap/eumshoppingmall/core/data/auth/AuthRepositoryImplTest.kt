package com.nativelap.eumshoppingmall.core.data.auth

import com.nativelap.eumshoppingmall.core.domain.auth.SocialLoginResult
import com.nativelap.eumshoppingmall.core.domain.auth.SocialProvider
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailCodeRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiEmailVerificationResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiExpirationResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiFindEmailRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiLegalDocument
import com.nativelap.eumshoppingmall.core.network.auth.ApiLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiMarketingConsentRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiMarketingConsentResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiPasswordResetConfirmRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSignupResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialLoginResponse
import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialSignupRequest
import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryImplTest {
    @Test
    fun emailLoginStoresTokensAndReturnsNoTokenValue() = runBlocking {
        val remote = FakeAuthRemoteDataSource()
        val tokenStore = FakeSecureTokenStore()
        val repository = AuthRepositoryImpl(remote, TokenRefreshCoordinator(tokenStore) { error("unused") })

        val result: Unit = repository.login("user@example.com", "password")

        assertEquals(Unit, result)
        assertEquals("access", tokenStore.access)
        assertEquals("refresh", tokenStore.refresh)
        val storedSession = requireNotNull(tokenStore.sessionTokens)
        val now = System.currentTimeMillis()
        assertEquals("access", storedSession.accessToken)
        assertTrue(
            storedSession.accessTokenExpiresAtEpochMillis in (now + 899_000)..(now + 901_000),
        )
        assertTrue(
            storedSession.refreshTokenExpiresAtEpochMillis in (now + 3_599_000)..(now + 3_601_000),
        )
    }

    @Test
    fun socialLoginReturnsTokenlessSignedInResultAndStoresTokens() = runBlocking {
        val remote = FakeAuthRemoteDataSource().apply {
            socialLoginResponse = ApiSocialLoginResponse(
                signupRequired = false,
                accessToken = "social-access",
                expiresIn = 900,
                refreshToken = "social-refresh",
                refreshTokenExpiresIn = 3600,
            )
        }
        val tokenStore = FakeSecureTokenStore()
        val repository = AuthRepositoryImpl(remote, TokenRefreshCoordinator(tokenStore) { error("unused") })

        val result = repository.socialLogin(SocialProvider.Google, "identity-token")

        assertSame(SocialLoginResult.SignedIn, result)
        assertEquals("social-access", tokenStore.access)
        assertEquals("social-refresh", tokenStore.refresh)
    }

    @Test
    fun socialSignupStoresTokensAndReturnsNoTokenValue() = runBlocking {
        val tokenStore = FakeSecureTokenStore()
        val repository = AuthRepositoryImpl(FakeAuthRemoteDataSource(), TokenRefreshCoordinator(tokenStore) { error("unused") })

        val result: Unit = repository.completeSocialSignup("signup-token", "Name", null, true, true, null)

        assertEquals(Unit, result)
        assertEquals("access", tokenStore.access)
        assertEquals("refresh", tokenStore.refresh)
    }

    @Test
    fun logoutWaitsForRefreshEvenBeyondRemoteTimeout() = runBlocking {
        val store = FakeSecureTokenStore()
        store.saveTokens("old-access", "old-refresh")
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<ApiTokenPair>()
        val coordinator = TokenRefreshCoordinator(store) {
            started.complete(Unit)
            finish.await()
        }
        val repository = AuthRepositoryImpl(FakeAuthRemoteDataSource(), coordinator, logoutRevokeTimeoutMillis = 10)
        val refresh = async { coordinator.refreshAfterUnauthorized("old-access") }
        started.await()
        val logout = async { repository.logout() }
        delay(50)
        assertEquals(false, logout.isCompleted)
        finish.complete(ApiTokenPair("rotated-access", 900, "rotated-refresh", 3600))
        refresh.await()
        logout.await()
        assertEquals(false, store.hasSession.value)
        assertEquals(null, store.refreshToken())
    }

    @Test
    fun remoteRevokeTimeoutStillLeavesLocalSessionCleared() = runBlocking {
        val remote = FakeAuthRemoteDataSource().apply {
            finishLogout = CompletableDeferred()
        }
        val store = FakeSecureTokenStore()
        store.saveTokens("access", "refresh")
        val repository = AuthRepositoryImpl(remote, TokenRefreshCoordinator(store) { error("unused") }, logoutRevokeTimeoutMillis = 10)

        val failure = runCatching { repository.logout() }.exceptionOrNull()

        assertTrue(failure is kotlinx.coroutines.TimeoutCancellationException)
        assertEquals(false, store.hasSession.value)
        assertEquals(null, store.refreshToken())
    }

    @Test
    fun cancellingLogoutCallerDoesNotCancelRemoteRevoke() = runBlocking {
        val remote = FakeAuthRemoteDataSource()
        remote.logoutStarted = CompletableDeferred()
        remote.finishLogout = CompletableDeferred()
        val tokenStore = FakeSecureTokenStore()
        tokenStore.saveTokens("access", "refresh")
        val repository = AuthRepositoryImpl(remote, TokenRefreshCoordinator(tokenStore) { error("unused") })
        val logout = launch { repository.logout() }

        remote.logoutStarted?.await()
        logout.cancel()
        yield()

        assertEquals(false, logout.isCompleted)
        remote.finishLogout?.complete(Unit)
        logout.cancelAndJoin()
        assertEquals(1, remote.logoutCalls)
        assertEquals(false, tokenStore.hasSession.value)
    }
}

private class FakeAuthRemoteDataSource : AuthRemoteDataSource {
    var socialLoginResponse = ApiSocialLoginResponse()
    var logoutStarted: CompletableDeferred<Unit>? = null
    var finishLogout: CompletableDeferred<Unit>? = null
    var logoutCalls = 0
    private val tokens = ApiTokenPair("access", 900, "refresh", 3600)

    override suspend fun login(request: ApiLoginRequest) = tokens
    override suspend fun socialLogin(provider: String, request: ApiSocialLoginRequest) = socialLoginResponse
    override suspend fun completeSocialSignup(request: ApiSocialSignupRequest) = tokens
    override suspend fun requestEmailVerification(request: ApiEmailRequest) = ApiExpirationResponse("later")
    override suspend fun confirmEmailVerification(request: ApiEmailCodeRequest) = ApiEmailVerificationResponse("verification", "later")
    override suspend fun signup(request: ApiSignupRequest) = ApiSignupResponse(email = request.email, name = request.name)
    override suspend fun findEmail(request: ApiFindEmailRequest) = Unit
    override suspend fun requestPasswordReset(request: ApiEmailRequest) = Unit
    override suspend fun confirmPasswordReset(request: ApiPasswordResetConfirmRequest) = Unit
    override suspend fun legalDocument(type: String) = ApiLegalDocument(type, "1", "title", "today", "body")
    override suspend fun updateMarketingConsent(request: ApiMarketingConsentRequest) = ApiMarketingConsentResponse(request.agreed, "today")
    override suspend fun logout(request: ApiRefreshRequest, accessToken: String) {
        logoutCalls += 1
        logoutStarted?.complete(Unit)
        finishLogout?.await()
    }
}

private class FakeSecureTokenStore : SecureTokenStore {
    override fun hasValidSession(): Boolean = hasSession.value
    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean {
        if (refreshToken() != expectedRefreshToken) return false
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
        if (refreshToken() != expectedRefreshToken) return false
        clear()
        return true
    }

    private val hasActiveSession = MutableStateFlow(false)
    var access: String? = null
        private set
    var refresh: String? = null
        private set
    var sessionTokens: SessionTokens? = null
        private set

    override val hasSession: StateFlow<Boolean> = hasActiveSession
    override fun publishSessionState(isActive: Boolean) {
        hasActiveSession.value = isActive
    }
    override fun accessToken() = access
    override suspend fun refreshToken() = refresh
    override suspend fun saveAccessToken(token: String) {
        access = token
        hasActiveSession.value = true
    }
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
        hasActiveSession.value = true
    }
    override suspend fun saveSession(tokens: SessionTokens) {
        sessionTokens = tokens
        access = tokens.accessToken
        refresh = tokens.refreshToken
        hasActiveSession.value = true
    }
    override suspend fun clear() {
        access = null
        refresh = null
        hasActiveSession.value = false
    }
}
