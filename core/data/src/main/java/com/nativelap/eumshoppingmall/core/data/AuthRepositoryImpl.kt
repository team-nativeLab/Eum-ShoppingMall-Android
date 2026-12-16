package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.auth.LoginRepository
import com.nativelap.eumshoppingmall.core.domain.auth.LoginResult
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiExecutor
import com.nativelap.eumshoppingmall.core.network.ApiLoginRequest
import com.nativelap.eumshoppingmall.core.network.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.RefreshFailureDisposition
import com.nativelap.eumshoppingmall.core.network.refreshFailureDisposition
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AuthRepositoryImpl(
    private val apiService: ApiService,
    private val apiExecutor: ApiExecutor,
    private val tokenStore: SecureTokenStore,
) : LoginRepository {
    private val refreshMutex = Mutex()

    override suspend fun login(email: String, password: CharArray): LoginResult = try {
        val tokens = apiExecutor.execute { apiService.login(ApiLoginRequest(email, password.concatToString())) }
        tokenStore.saveSession(tokens.toSessionTokens())
        LoginResult.Success
    } catch (exception: ApiException) {
        when (exception.error.code) {
            "INVALID_CREDENTIALS", "LOGIN_FAILED" -> LoginResult.InvalidCredentials
            "CAPTCHA_REQUIRED" -> LoginResult.CaptchaRequired
            else -> LoginResult.Unavailable
        }
    } finally {
        password.fill('\u0000')
    }

    suspend fun refreshSession(): Boolean = refreshMutex.withLock {
        val refreshToken = tokenStore.refreshToken() ?: return@withLock false
        try {
            val rotated = apiExecutor.execute { apiService.refresh(ApiRefreshRequest(refreshToken)) }
            tokenStore.saveRefreshedSession(refreshToken, rotated.toSessionTokens())
        } catch (exception: ApiException) {
            if (refreshFailureDisposition(exception.error) == RefreshFailureDisposition.INVALID_CREDENTIALS) {
                tokenStore.clearIfRefreshTokenMatches(refreshToken)
            }
            false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun logout() {
        try {
            val refreshToken = tokenStore.refreshToken()
            val accessToken = tokenStore.accessToken()
            if (refreshToken != null && accessToken != null) {
                apiExecutor.executeUnit { apiService.logout(ApiRefreshRequest(refreshToken), "Bearer $accessToken") }
            }
        } finally {
            tokenStore.clear()
        }
    }
}

private fun com.nativelap.eumshoppingmall.core.network.ApiAppTokens.toSessionTokens(): SessionTokens {
    val now = System.currentTimeMillis()
    return SessionTokens(accessToken, now + expiresIn * 1000, refreshToken, now + refreshTokenExpiresIn * 1000)
}
