package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.StateFlow

fun interface SessionTokenProvider {
    fun accessToken(): String?
    fun accessTokenSnapshot(): AccessTokenSnapshot? = accessToken()?.let { AccessTokenSnapshot(it, 0L) }
}

data class AccessTokenSnapshot(val token: String, val generation: Long)

interface SecureTokenStore : SessionTokenProvider {
    val sessionState: StateFlow<Boolean>
    fun hasValidSession(): Boolean
    suspend fun refreshToken(): String?
    suspend fun saveAccessToken(token: String)
    suspend fun saveSession(tokens: SessionTokens)
    suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean
    suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean
    suspend fun takeSessionIfGenerationMatches(generation: Long): SessionTokens?
    suspend fun clear()
}

data class SessionTokens(
    val accessToken: String,
    val accessTokenExpiresAtEpochMillis: Long,
    val refreshToken: String,
    val refreshTokenExpiresAtEpochMillis: Long,
)

fun interface SessionRefreshHandler {
    suspend fun refreshSession(expectedGeneration: Long): Boolean
}
