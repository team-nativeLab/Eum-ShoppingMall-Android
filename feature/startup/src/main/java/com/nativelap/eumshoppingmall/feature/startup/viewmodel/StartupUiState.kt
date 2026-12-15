package com.nativelap.eumshoppingmall.feature.startup.viewmodel

import com.nativelap.eumshoppingmall.core.model.AppConfig

sealed interface StartupUiState {
    data object Loading : StartupUiState
    data class Success(val config: AppConfig) : StartupUiState
    data class Error(val httpStatus: Int?, val code: String?, val message: String?) : StartupUiState
}
