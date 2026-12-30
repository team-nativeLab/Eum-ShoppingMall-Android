package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.network.ApiAuthResult
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppAuthRepositorySessionTest {
    @Test
    fun clearingAccountSessionAlsoInvalidatesCoordinatorSnapshotAndOldRequestEpoch() = runBlocking {
        val tokenStore = FakeSecureTokenStore("old-access", "old-refresh")
        val coordinator = TokenRefreshCoordinator(tokenStore) { error("old request must not refresh") }
        val repository = AppAuthRepositoryImpl(FakeAppAuthRemoteDataSource(), tokenStore, SessionExpiredEventBus(), coordinator)
        val oldRequestEpoch = coordinator.sessionSnapshot().epoch

        repository.clearSession()

        assertNull(coordinator.sessionSnapshot().accessToken)
        assertEquals(oldRequestEpoch + 1, coordinator.sessionSnapshot().epoch)
        assertNull(coordinator.refreshAfterUnauthorized("old-access", oldRequestEpoch))
        assertNull(tokenStore.refreshToken())
    }
}

private class FakeSecureTokenStore(
    private var access: String?,
    private var refresh: String?,
) : SecureTokenStore {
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

    private val mutableHasSession = MutableStateFlow(access != null)
    override val hasSession: StateFlow<Boolean> = mutableHasSession
    override fun publishSessionState(isActive: Boolean) {
        mutableHasSession.value = isActive
    }
    override fun accessToken() = access
    override suspend fun refreshToken() = refresh
    override suspend fun saveAccessToken(token: String) {
        access = token
        mutableHasSession.value = true
    }
    override suspend fun saveSession(tokens: SessionTokens) = saveTokens(tokens.accessToken, tokens.refreshToken)
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
        mutableHasSession.value = true
    }
    override suspend fun clear() {
        access = null
        refresh = null
        mutableHasSession.value = false
    }
}

private class FakeAppAuthRemoteDataSource : AppAuthRemoteDataSource {
    override suspend fun login(email: String, password: String) = ApiAuthResult()
    override suspend fun refresh(refreshToken: String) = ApiAuthResult()
    override suspend fun logout(accessToken: String, refreshToken: String) = Unit
    override suspend fun socialLogin(provider: String, token: String) = ApiAuthResult()
    override suspend fun socialSignup(request: com.nativelap.eumshoppingmall.core.network.ApiSocialSignupRequest) = ApiAuthResult()
}
