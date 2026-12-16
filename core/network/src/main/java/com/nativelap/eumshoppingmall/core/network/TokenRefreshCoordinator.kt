package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.network.auth.ApiTokenPair
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TokenRefreshCoordinator(
    private val tokenStore: SecureTokenStore,
    private val refresh: suspend (String) -> ApiTokenPair,
    private val sessionExpiredEvents: SessionExpiredEventBus? = null,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
) : SessionTokenSnapshotProvider {
    constructor(
        tokenStore: SecureTokenStore,
        refresh: suspend (String) -> ApiTokenPair,
    ) : this(tokenStore, refresh, null)

    private val mutex = Mutex()

    @Volatile
    private var publishedSession = SessionTokenSnapshot(tokenStore.accessToken(), 0)

    override fun sessionSnapshot(): SessionTokenSnapshot = publishedSession

    override fun accessToken(): String? = accessTokenSnapshot()?.token

    override fun accessTokenSnapshot(): com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot? = tokenStore.accessTokenSnapshot()?.takeIf { it.token == publishedSession.accessToken }

    suspend fun refreshAfterUnauthorized(
        failedAccessToken: String,
        requestEpoch: Long = publishedSession.epoch,
    ): String? = mutex.withLock {
        val currentSession = publishedSession
        if (requestEpoch != currentSession.epoch) return null
        val currentAccessToken = currentSession.accessToken ?: return null
        if (currentAccessToken != failedAccessToken) return currentAccessToken
        refreshCurrentSession()
    }

    suspend fun saveTokens(tokens: ApiTokenPair) = mutex.withLock {
        tokenStore.saveSession(tokens.toSessionTokens(nowEpochMillis()))
        publishNewSession(tokens.accessToken)
    }

    suspend fun restoreSession(expectedGeneration: Long? = null): Boolean = mutex.withLock {
        if (expectedGeneration != null && tokenStore.accessTokenSnapshot()?.generation != expectedGeneration) return@withLock false
        refreshCurrentSession() != null
    }

    suspend fun logout(revoke: suspend (String) -> Unit) = logoutWithAccess { _, refresh -> revoke(refresh) }

    suspend fun logoutWithAccess(
        expectedGeneration: Long? = null,
        revoke: suspend (String?, String) -> Unit,
    ) {
        val requestedGeneration = expectedGeneration ?: tokenStore.accessTokenSnapshot()?.generation ?: return
        var clearFailure: Exception? = null
        val (accessToken, refreshToken) = mutex.withLock {
            if (tokenStore.accessTokenSnapshot()?.generation != requestedGeneration) return
            val pendingAccessToken = publishedSession.accessToken
            val pendingRefreshToken = tokenStore.refreshToken()
            publishNewSession(null)
            try {
                tokenStore.clear()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                clearFailure = failure
            }
            pendingAccessToken to pendingRefreshToken
        }

        var revokeFailure: Exception? = null
        try {
            if (refreshToken != null) revoke(accessToken, refreshToken)
        } catch (cancelled: CancellationException) {
            clearFailure?.let(cancelled::addSuppressed)
            throw cancelled
        } catch (failure: Exception) {
            revokeFailure = failure
        }

        when {
            clearFailure != null && revokeFailure != null -> {
                clearFailure!!.addSuppressed(revokeFailure!!)
                throw clearFailure!!
            }

            clearFailure != null -> throw clearFailure!!

            revokeFailure != null -> throw revokeFailure!!
        }
    }

    suspend fun expireSessionIfGenerationMatches(generation: Long) {
        mutex.withLock {
            if (tokenStore.accessTokenSnapshot()?.generation == generation) clearSessionLocked()
        }
    }

    suspend fun expireSession() {
        mutex.withLock {
            clearSessionLocked()
        }
    }

    private suspend fun refreshCurrentSession(): String? {
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: return null
        val sessionAtRefreshStart = publishedSession
        val refreshToken = tokenStore.refreshToken() ?: return clearSessionLocked()
        return try {
            val rotatedTokens = refresh(refreshToken)
            if (!tokenStore.saveRefreshedSession(refreshToken, rotatedTokens.toSessionTokens(nowEpochMillis()))) return null
            publishRotatedAccessToken(rotatedTokens.accessToken, sessionAtRefreshStart.epoch)
            rotatedTokens.accessToken
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (clearRefreshedSessionIfCurrent(refreshToken)) {
                publishNewSession(null)
                sessionExpiredEvents?.emit(generation)
            }
            null
        }
    }

    private suspend fun clearRefreshedSessionIfCurrent(refreshToken: String): Boolean = try {
        tokenStore.clearIfRefreshTokenMatches(refreshToken)
    } catch (failure: Exception) {
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: -1L
        publishNewSession(null)
        sessionExpiredEvents?.emit(generation)
        throw failure
    }

    private suspend fun clearSessionLocked(): String? {
        val generation = tokenStore.accessTokenSnapshot()?.generation ?: -1L
        try {
            tokenStore.clear()
        } finally {
            publishNewSession(null)
            sessionExpiredEvents?.emit(generation)
        }
        return null
    }

    private fun publishNewSession(accessToken: String?) {
        val nextEpoch = publishedSession.epoch + 1
        publishedSession = SessionTokenSnapshot(accessToken, nextEpoch)
        tokenStore.publishSessionState(accessToken != null)
    }

    private fun publishRotatedAccessToken(accessToken: String, epoch: Long) {
        publishedSession = SessionTokenSnapshot(accessToken, epoch)
        tokenStore.publishSessionState(true)
    }
}

private fun ApiTokenPair.toSessionTokens(nowEpochMillis: Long): SessionTokens = SessionTokens(
    accessToken = accessToken,
    accessTokenExpiresAtEpochMillis = tokenExpiryEpochMillis(nowEpochMillis, expiresIn),
    refreshToken = refreshToken,
    refreshTokenExpiresAtEpochMillis = tokenExpiryEpochMillis(nowEpochMillis, refreshTokenExpiresIn),
)

private fun tokenExpiryEpochMillis(nowEpochMillis: Long, expiresInSeconds: Long): Long {
    require(expiresInSeconds > 0) { "Token expiry must be a positive number of seconds" }
    return Math.addExact(nowEpochMillis, Math.multiplyExact(expiresInSeconds, 1_000L))
}

internal interface SessionTokenSnapshotProvider : com.nativelap.eumshoppingmall.core.session.SessionTokenProvider {
    fun sessionSnapshot(): SessionTokenSnapshot
}

data class SessionTokenSnapshot(val accessToken: String?, val epoch: Long)

internal data class RequestSessionEpoch(val value: Long)
