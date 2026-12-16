package com.nativelap.eumshoppingmall.core.network

import android.util.Log
import com.nativelap.eumshoppingmall.core.session.SessionTokenProvider
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClients {
    fun json(): Json = Json { ignoreUnknownKeys = true }

    fun publicOkHttp(
        enableLogging: Boolean,
        connectTimeoutMillis: Long,
        readTimeoutMillis: Long,
        writeTimeoutMillis: Long,
    ): OkHttpClient = OkHttpClient.Builder()
        .configureTimeouts(connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
        .apply {
            if (enableLogging) {
                addInterceptor(
                    HttpLoggingInterceptor { message ->
                        val redactedMessage = message.replace(Regex("https?://\\S+")) { match ->
                            match.value.substringBefore('?') + if ('?' in match.value) "?[REDACTED]" else ""
                        }
                        Log.d("EumNetwork", redactedMessage)
                    }.apply { level = HttpLoggingInterceptor.Level.BASIC },
                )
            }
        }
        .build()

    fun authenticatedOkHttp(
        baseUrl: String,
        tokenProvider: SessionTokenProvider,
        connectTimeoutMillis: Long,
        readTimeoutMillis: Long,
        writeTimeoutMillis: Long,
        authenticator: Authenticator? = null,
    ): OkHttpClient {
        val configuredOrigin = baseUrl.toHttpUrl()
        return OkHttpClient.Builder()
            .configureTimeouts(connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
            .addInterceptor(AuthenticatedTokenInterceptor(configuredOrigin, tokenProvider))
            .apply { authenticator?.let(::authenticator) }
            .build()
    }

    fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
        .build()

    internal fun isAllowedTokenOrigin(configuredOrigin: HttpUrl, requestUrl: HttpUrl): Boolean = configuredOrigin.scheme == "https" &&
        requestUrl.scheme == configuredOrigin.scheme &&
        requestUrl.host == configuredOrigin.host &&
        requestUrl.port == configuredOrigin.port

    private fun OkHttpClient.Builder.configureTimeouts(
        connectTimeoutMillis: Long,
        readTimeoutMillis: Long,
        writeTimeoutMillis: Long,
    ): OkHttpClient.Builder = apply {
        connectTimeout(connectTimeoutMillis, TimeUnit.MILLISECONDS)
        readTimeout(readTimeoutMillis, TimeUnit.MILLISECONDS)
        writeTimeout(writeTimeoutMillis, TimeUnit.MILLISECONDS)
    }
}

internal class AuthenticatedTokenInterceptor(
    private val configuredOrigin: HttpUrl,
    private val tokenProvider: SessionTokenProvider,
) : okhttp3.Interceptor {
    override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
        val requestUrl = chain.request().url
        val request = chain.request().newBuilder()
            .removeHeader("Authorization")
            .apply {
                if (NetworkClients.isAllowedTokenOrigin(configuredOrigin, requestUrl)) {
                    val session = tokenProvider as? SessionTokenSnapshotProvider
                    if (session != null) {
                        val snapshot = session.sessionSnapshot()
                        snapshot.accessToken?.let { token ->
                            header("Authorization", "Bearer $token")
                            tag(RequestSessionEpoch::class.java, RequestSessionEpoch(snapshot.epoch))
                        }
                    } else {
                        tokenProvider.accessToken()?.let { token ->
                            header("Authorization", "Bearer $token")
                        }
                    }
                }
            }
            .build()
        return chain.proceed(request)
    }
}

class AuthenticatedRetrofitFactory(
    private val baseUrl: String,
    private val json: Json,
    private val connectTimeoutMillis: Long,
    private val readTimeoutMillis: Long,
    private val writeTimeoutMillis: Long,
) {
    fun create(tokenProvider: SessionTokenProvider, authenticator: Authenticator? = null): Retrofit = NetworkClients.retrofit(
        baseUrl = baseUrl,
        client = NetworkClients.authenticatedOkHttp(
            baseUrl = baseUrl,
            tokenProvider = tokenProvider,
            connectTimeoutMillis = connectTimeoutMillis,
            readTimeoutMillis = readTimeoutMillis,
            writeTimeoutMillis = writeTimeoutMillis,
            authenticator = authenticator,
        ),
        json = json,
    )
}
