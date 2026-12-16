package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.StateFlow

/** Provides a current access token to authenticated clients without defining refresh policy. */
fun interface SessionTokenProvider {
    fun accessToken(): String?
}

/** Secure persistence contract; a platform implementation must be supplied before authenticated use. */
interface SecureTokenStore : SessionTokenProvider {
    val hasSession: StateFlow<Boolean>
    fun publishSessionState(isActive: Boolean)
    fun hasValidSession(): Boolean = hasSession.value
    suspend fun refreshToken(): String?
    suspend fun saveAccessToken(token: String)
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun saveSession(tokens: SessionTokens) = saveTokens(tokens.accessToken, tokens.refreshToken)
    suspend fun clear()
}

data class SessionTokens(
    val accessToken: String,
    val accessTokenExpiresAtEpochMillis: Long,
    val refreshToken: String,
    val refreshTokenExpiresAtEpochMillis: Long,
) {
    fun hasValidRefreshToken(nowEpochMillis: Long): Boolean = refreshTokenExpiresAtEpochMillis > nowEpochMillis
}

fun interface SessionRefreshHandler {
    suspend fun refreshSession(): Boolean
}
