package com.nativelap.eumshoppingmall.core.domain.auth

class LogoutUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke() = repository.logout()
}
