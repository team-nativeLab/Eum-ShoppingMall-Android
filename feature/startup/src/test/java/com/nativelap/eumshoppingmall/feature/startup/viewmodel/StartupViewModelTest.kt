package com.nativelap.eumshoppingmall.feature.startup.viewmodel

import com.nativelap.eumshoppingmall.core.domain.AppConfigFailure
import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.GetAppConfigUseCase
import com.nativelap.eumshoppingmall.core.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartupViewModelTest {
    @Test
    fun duplicateLoadCallsShareOneSuccessfulRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val config = AppConfig("1.0", "2.0", true, "Maintenance")
            var calls = 0
            val viewModel = StartupViewModel(
                GetAppConfigUseCase(
                    object : AppConfigRepository {
                        override suspend fun getAppConfig(): AppConfig {
                            calls += 1
                            return config
                        }
                    },
                ),
            )

            viewModel.loadIfNeeded()
            viewModel.loadIfNeeded()
            advanceUntilIdle()

            assertEquals(1, calls)
            assertEquals(StartupUiState.Success(config), viewModel.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun requestFailureIsRetainedInUiState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = StartupViewModel(
                GetAppConfigUseCase(
                    object : AppConfigRepository {
                        override suspend fun getAppConfig(): AppConfig = throw AppConfigFailure(503, "MAINTENANCE", "Please retry")
                    },
                ),
            )

            viewModel.loadIfNeeded()
            advanceUntilIdle()

            assertEquals(StartupUiState.Error(503, "MAINTENANCE", "Please retry"), viewModel.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
