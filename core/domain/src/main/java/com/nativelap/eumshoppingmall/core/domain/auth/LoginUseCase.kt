package com.nativelap.eumshoppingmall.core.domain.auth

class LoginUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(email: String, password: CharArray): LoginResult = repository.login(email, password)
}
