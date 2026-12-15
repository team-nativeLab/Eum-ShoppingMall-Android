package com.nativelap.eumshoppingmall.di

import androidx.lifecycle.SavedStateHandle
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.verify.verify

class AppModulesTest {
    @Test
    fun appModulesHaveResolvableDependencies() {
        module {
            includes(
                networkModule("https://example.test/", enableLogging = false),
                dataModule,
                startupModule,
            )
        }.verify(extraTypes = listOf(SavedStateHandle::class))
    }
}
