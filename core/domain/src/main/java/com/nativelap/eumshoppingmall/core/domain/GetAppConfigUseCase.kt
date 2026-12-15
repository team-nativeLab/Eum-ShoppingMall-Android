package com.nativelap.eumshoppingmall.core.domain

class GetAppConfigUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke() = repository.getAppConfig()
}
