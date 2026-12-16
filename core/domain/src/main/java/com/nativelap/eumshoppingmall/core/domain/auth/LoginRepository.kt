package com.nativelap.eumshoppingmall.core.domain.auth

enum class LoginResult { Success, InvalidCredentials, CaptchaRequired, Unavailable }

interface LoginRepository {
    suspend fun login(email: String, password: CharArray): LoginResult
    suspend fun logout()
}
