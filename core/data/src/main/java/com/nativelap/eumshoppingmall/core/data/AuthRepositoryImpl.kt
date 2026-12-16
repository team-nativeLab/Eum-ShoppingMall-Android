package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppAuthRepository
import com.nativelap.eumshoppingmall.core.domain.AuthResult
import com.nativelap.eumshoppingmall.core.domain.auth.LoginRepository
import com.nativelap.eumshoppingmall.core.domain.auth.LoginResult
import com.nativelap.eumshoppingmall.core.network.ApiException

class AuthRepositoryImpl(private val auth: AppAuthRepository) : LoginRepository {
    override suspend fun login(email: String, password: CharArray): LoginResult = try {
        when (auth.login(email, password)) {
            AuthResult.Authenticated -> LoginResult.Success
            is AuthResult.SignupRequired -> LoginResult.Unavailable
        }
    } catch (exception: ApiException) {
        when (exception.error.code) {
            "INVALID_CREDENTIALS", "LOGIN_FAILED" -> LoginResult.InvalidCredentials
            "CAPTCHA_REQUIRED" -> LoginResult.CaptchaRequired
            else -> LoginResult.Unavailable
        }
    } finally {
        password.fill('\u0000')
    }

    override suspend fun logout() = auth.logout()
}
