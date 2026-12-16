package com.nativelap.eumshoppingmall.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class SessionAuthenticator(private val refreshCoordinator: TokenRefreshCoordinator) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.responseCount() >= MAX_AUTH_RETRIES) return null
        val failedAccessToken = response.request.header(AUTHORIZATION_HEADER)?.removePrefix(BEARER_PREFIX) ?: return null
        val requestEpoch = response.request.tag(RequestSessionEpoch::class.java)?.value ?: return null
        val rotatedAccessToken = runBlocking {
            refreshCoordinator.refreshAfterUnauthorized(failedAccessToken, requestEpoch)
        } ?: return null
        return response.request.newBuilder()
            .header(AUTHORIZATION_HEADER, "$BEARER_PREFIX$rotatedAccessToken")
            .build()
    }

    private fun Response.responseCount(): Int = generateSequence(this) { it.priorResponse }.count()

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        const val MAX_AUTH_RETRIES = 2
    }
}
