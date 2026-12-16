package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.network.auth.ApiRefreshRequest
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import okhttp3.OkHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit

const val PUBLIC_HTTP_CLIENT = "publicHttpClient"
const val AUTHENTICATED_RETROFIT_FACTORY = "authenticatedRetrofitFactory"
const val AUTHENTICATED_API_SERVICE = "authenticatedApiService"

fun networkModule(
    baseUrl: String,
    enableLogging: Boolean,
    connectTimeoutMillis: Long = BuildConfig.CONNECT_TIMEOUT_MILLIS,
    readTimeoutMillis: Long = BuildConfig.READ_TIMEOUT_MILLIS,
    writeTimeoutMillis: Long = BuildConfig.WRITE_TIMEOUT_MILLIS,
) = module {
    single { NetworkClients.json() }
    single<OkHttpClient>(named(PUBLIC_HTTP_CLIENT)) {
        NetworkClients.publicOkHttp(enableLogging, connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
    }
    single<Retrofit>(named(PUBLIC_HTTP_CLIENT)) {
        NetworkClients.retrofit(baseUrl, get(named(PUBLIC_HTTP_CLIENT)), get())
    }
    single<ApiService> { get<Retrofit>(named(PUBLIC_HTTP_CLIENT)).create(ApiService::class.java) }
    single<TokenRefreshCoordinator> {
        TokenRefreshCoordinator(get<SecureTokenStore>(), { refreshToken ->
            get<ApiExecutor>().execute { get<ApiService>().refresh(ApiRefreshRequest(refreshToken)) }
        }, get<SessionExpiredEventBus>())
    }
    single { SessionAuthenticator(get()) }
    single<AuthenticatedRetrofitFactory>(named(AUTHENTICATED_RETROFIT_FACTORY)) {
        AuthenticatedRetrofitFactory(baseUrl, get(), connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
    }
    single {
        get<AuthenticatedRetrofitFactory>(named(AUTHENTICATED_RETROFIT_FACTORY))
            .create(get<TokenRefreshCoordinator>(), get<SessionAuthenticator>())
            .create(AccountApiService::class.java)
    }
    single<ApiService>(named(AUTHENTICATED_API_SERVICE)) {
        get<AuthenticatedRetrofitFactory>(named(AUTHENTICATED_RETROFIT_FACTORY))
            .create(get<TokenRefreshCoordinator>(), get<SessionAuthenticator>())
            .create(ApiService::class.java)
    }
    single<AppAuthApiService> { get<Retrofit>(named(PUBLIC_HTTP_CLIENT)).create(AppAuthApiService::class.java) }
    single { ApiErrorParser(get()) }
    single { ApiExecutor(get()) }
}
