package com.nativelap.eumshoppingmall.core.network

import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertFalse
import org.junit.Test

class NetworkLoggingConfigurationTest {
    @Test
    fun debugConfigurationDoesNotEnableUrlLogging() {
        val client = NetworkClients.publicOkHttp(
            enableLogging = BuildConfig.ENABLE_NETWORK_LOGGING,
            connectTimeoutMillis = 1_000,
            readTimeoutMillis = 1_000,
            writeTimeoutMillis = 1_000,
        )

        assertFalse(client.interceptors.any { it is HttpLoggingInterceptor })
    }
}
