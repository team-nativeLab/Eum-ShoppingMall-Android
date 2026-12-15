package com.nativelap.eumshoppingmall.core.network

import okhttp3.OkHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit

const val PUBLIC_HTTP_CLIENT = "publicHttpClient"
const val AUTHENTICATED_RETROFIT_FACTORY = "authenticatedRetrofitFactory"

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
    single<AuthenticatedRetrofitFactory>(named(AUTHENTICATED_RETROFIT_FACTORY)) {
        AuthenticatedRetrofitFactory(baseUrl, get(), connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
    }
    single { ApiErrorParser(get()) }
    single { ApiExecutor(get()) }
}
