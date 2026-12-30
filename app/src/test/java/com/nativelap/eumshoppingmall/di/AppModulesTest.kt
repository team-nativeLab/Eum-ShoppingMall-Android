package com.nativelap.eumshoppingmall.di

import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.GetAppConfigUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository
import com.nativelap.eumshoppingmall.core.domain.auth.RestoreSessionUseCase
import com.nativelap.eumshoppingmall.core.network.AUTHENTICATED_API_SERVICE
import com.nativelap.eumshoppingmall.core.network.ApiService
import com.nativelap.eumshoppingmall.core.network.TokenRefreshCoordinator
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.sessionModule
import com.nativelap.eumshoppingmall.feature.auth.AuthViewModel
import com.nativelap.eumshoppingmall.feature.auth.authModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class AppModulesTest {
    @Test
    fun appAuthGraphResolvesAcrossCoreAndFeatureModules() {
        val app = koinApplication {
            allowOverride(true)
            modules(
                networkModule("https://example.test/", enableLogging = false),
                dataModule,
                sessionModule,
                authModule,
                startupModule,
                module {
                    single<SecureTokenStore> { FakeSecureTokenStore() }
                },
            )
        }

        try {
            val koin = app.koin
            assertNotNull(koin.get<AuthRepository>())
            assertNotNull(koin.get<SecureTokenStore>())
            assertNotNull(koin.get<TokenRefreshCoordinator>())
            assertNotNull(koin.get<ApiService>(named(AUTHENTICATED_API_SERVICE)))
            assertNotNull(koin.get<RestoreSessionUseCase>())
            assertNotNull(koin.get<AuthViewModel>())
            assertNotNull(koin.get<GetAppConfigUseCase>())
            assertNotNull(koin.get<AppConfigRepository>())
        } finally {
            app.close()
        }
    }
}

private class FakeSecureTokenStore : SecureTokenStore {
    override suspend fun takeSessionIfGenerationMatches(generation: Long): com.nativelap.eumshoppingmall.core.session.SessionTokens? = null
    override fun hasValidSession() = false
    override suspend fun saveSession(tokens: com.nativelap.eumshoppingmall.core.session.SessionTokens) = Unit
    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: com.nativelap.eumshoppingmall.core.session.SessionTokens) = false
    override suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String) = false
    override val hasSession: StateFlow<Boolean> = MutableStateFlow(false)
    override fun publishSessionState(isActive: Boolean) = Unit
    override fun accessToken(): String? = null
    override suspend fun refreshToken(): String? = null
    override suspend fun saveAccessToken(token: String) = Unit
    override suspend fun saveTokens(accessToken: String, refreshToken: String) = Unit
    override suspend fun clear() = Unit
}
