package com.nativelap.eumshoppingmall.core.session

/** Provides a current access token to authenticated clients without defining refresh policy. */
fun interface SessionTokenProvider {
    fun accessToken(): String?
}

/** Secure persistence contract; a platform implementation must be supplied before authenticated use. */
interface SecureTokenStore : SessionTokenProvider {
    suspend fun saveAccessToken(token: String)
    suspend fun clear()
}
