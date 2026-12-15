package com.nativelap.eumshoppingmall.core.session

/** Provides a current access token to authenticated clients without defining refresh policy. */
fun interface SessionTokenProvider {
    fun accessToken(): String?
}

/** Secure persistence contract; a platform implementation must be supplied before authenticated use. */
interface SecureTokenStore : SessionTokenProvider {
    fun hasValidSession(): Boolean
    suspend fun refreshToken(): String?
    suspend fun saveAccessToken(token: String)
    suspend fun saveSession(tokens: SessionTokens)
    suspend fun clear()
}

data class SessionTokens(
    val accessToken: String,
    val accessTokenExpiresAtEpochMillis: Long,
    val refreshToken: String,
    val refreshTokenExpiresAtEpochMillis: Long,
)

fun interface SessionRefreshHandler {
    suspend fun refreshSession(): Boolean
}
