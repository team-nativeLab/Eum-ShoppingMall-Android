package com.nativelap.eumshoppingmall.core.domain

import com.nativelap.eumshoppingmall.core.model.AppConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetAppConfigUseCaseTest {
    @Test
    fun delegatesToRepositoryAndReturnsConfig() = runBlocking {
        val expected = AppConfig("1.0", "2.0", false, null)
        var calls = 0
        val repository = object : AppConfigRepository {
            override suspend fun getAppConfig(): AppConfig {
                calls += 1
                return expected
            }
        }

        val result = GetAppConfigUseCase(repository)()

        assertEquals(expected, result)
        assertEquals(1, calls)
    }
}
