package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.StateFlow

/** Provides a current access token to authenticated clients without defining refresh policy. */
fun interface SessionTokenProvider {
    fun accessToken(): String?

    fun accessTokenSnapshot(): AccessTokenSnapshot? = accessToken()?.let { AccessTokenSnapshot(it, 0L) }
}

data class AccessTokenSnapshot(val token: String, val generation: Long)

/** Secure persistence contract; a platform implementation must be supplied before authenticated use. */
interface SecureTokenStore : SessionTokenProvider {
    val sessionState: StateFlow<Boolean>
    suspend fun saveSession(tokens: SessionTokens)
    suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean
    suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean
    suspend fun refreshToken(): String?
    suspend fun clear()
}

data class SessionTokens(
    val accessToken: String,
    val accessTokenExpiresAtEpochMillis: Long,
    val refreshToken: String,
    val refreshTokenExpiresAtEpochMillis: Long,
)
