package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigFailure
import com.nativelap.eumshoppingmall.core.network.ApiAppConfig
import com.nativelap.eumshoppingmall.core.network.ApiError
import com.nativelap.eumshoppingmall.core.network.ApiException
import com.nativelap.eumshoppingmall.core.network.ApiFieldError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class AppConfigRepositoryImplTest {
    @Test
    fun mapperRetainsOptionalFields() {
        val result = ApiAppConfig(minVersion = "1.0").toDomain()

        assertEquals("1.0", result.minVersion)
        assertEquals(null, result.latestVersion)
        assertEquals(null, result.maintenance)
        assertEquals(null, result.maintenanceMessage)
    }

    @Test
    fun mapsApiFailureStatusAndCodeIntoDomainFailure() {
        val remoteDataSource = object : AppConfigRemoteDataSource {
            override suspend fun getAppConfig(): ApiAppConfig = throw ApiException(
                ApiError.Http(503, "MAINTENANCE", "Please retry", listOf(ApiFieldError("app", "closed"))),
            )
        }

        val thrown = assertThrows(AppConfigFailure::class.java) {
            runBlocking { AppConfigRepositoryImpl(remoteDataSource).getAppConfig() }
        }

        assertEquals(503, thrown.httpStatus)
        assertEquals("MAINTENANCE", thrown.code)
    }

    @Test
    fun propagatesCancellationWithoutMapping() {
        val cancellation = CancellationException("cancelled")
        val remoteDataSource = object : AppConfigRemoteDataSource {
            override suspend fun getAppConfig(): ApiAppConfig = throw cancellation
        }

        val thrown = assertThrows(CancellationException::class.java) {
            runBlocking { AppConfigRepositoryImpl(remoteDataSource).getAppConfig() }
        }

        assertSame(cancellation, thrown)
    }
}
