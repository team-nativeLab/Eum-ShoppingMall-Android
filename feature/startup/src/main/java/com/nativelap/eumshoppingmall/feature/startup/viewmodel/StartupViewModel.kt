package com.nativelap.eumshoppingmall.feature.startup.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.AppConfigFailure
import com.nativelap.eumshoppingmall.core.domain.GetAppConfigUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StartupViewModel(private val getAppConfig: GetAppConfigUseCase) : ViewModel() {
    private val mutableState = MutableStateFlow<StartupUiState>(StartupUiState.Loading)
    val state: StateFlow<StartupUiState> = mutableState.asStateFlow()
    private var requestStarted = false

    fun loadIfNeeded() {
        if (requestStarted) return
        requestStarted = true
        viewModelScope.launch {
            mutableState.value = StartupUiState.Loading
            try {
                mutableState.value = StartupUiState.Success(getAppConfig())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AppConfigFailure) {
                mutableState.value = StartupUiState.Error(failure.httpStatus, failure.code, failure.message)
            } catch (failure: Exception) {
                mutableState.value = StartupUiState.Error(null, null, failure.message)
            }
        }
    }
}
