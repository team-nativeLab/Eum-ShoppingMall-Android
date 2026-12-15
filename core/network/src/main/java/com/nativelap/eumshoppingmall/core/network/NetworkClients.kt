package com.nativelap.eumshoppingmall.core.network

import android.util.Log
import com.nativelap.eumshoppingmall.core.session.SessionRefreshHandler
import com.nativelap.eumshoppingmall.core.session.SessionTokenProvider
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Route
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
        refreshHandler: SessionRefreshHandler? = null,
    ): OkHttpClient {
        val configuredOrigin = baseUrl.toHttpUrl()
        return OkHttpClient.Builder()
            .configureTimeouts(connectTimeoutMillis, readTimeoutMillis, writeTimeoutMillis)
            .addInterceptor(AuthenticatedTokenInterceptor(configuredOrigin, tokenProvider))
            .apply { if (refreshHandler != null) authenticator(SessionTokenAuthenticator(tokenProvider, refreshHandler)) }
            .build()
    }

    fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
        .build()

    internal fun isAllowedTokenOrigin(configuredOrigin: HttpUrl, requestUrl: HttpUrl): Boolean = configuredOrigin.scheme == "https" &&
        configuredOrigin.host == API_HOST &&
        configuredOrigin.port == API_PORT &&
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
                    tokenProvider.accessToken()?.let { token ->
                        header("Authorization", "Bearer $token")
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
    private val refreshHandler: SessionRefreshHandler? = null,
) {
    fun create(tokenProvider: SessionTokenProvider): Retrofit = NetworkClients.retrofit(
        baseUrl = baseUrl,
        client = NetworkClients.authenticatedOkHttp(
            baseUrl = baseUrl,
            tokenProvider = tokenProvider,
            connectTimeoutMillis = connectTimeoutMillis,
            readTimeoutMillis = readTimeoutMillis,
            writeTimeoutMillis = writeTimeoutMillis,
            refreshHandler = refreshHandler,
        ),
        json = json,
    )
}

internal class SessionTokenAuthenticator(
    private val tokenProvider: SessionTokenProvider,
    private val refreshHandler: SessionRefreshHandler,
) : Authenticator {
    private val lock = Any()

    override fun authenticate(route: Route?, response: okhttp3.Response): okhttp3.Request? {
        if (response.authenticationRetryCount() >= MAX_AUTHENTICATION_RETRIES) return null
        if (response.request.url.encodedPath.contains("/app/auth/")) return null
        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ") ?: return null
        tokenProvider.accessToken()?.takeIf { it != failedToken }?.let { return response.request.newBuilder().header("Authorization", "Bearer $it").build() }
        return synchronized(lock) {
            tokenProvider.accessToken()?.takeIf { it != failedToken }?.let { return@synchronized response.request.newBuilder().header("Authorization", "Bearer $it").build() }
            try {
                if (runBlocking { refreshHandler.refreshSession() }) {
                    tokenProvider.accessToken()?.let { token -> response.request.newBuilder().header("Authorization", "Bearer $token").build() }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

private fun okhttp3.Response.authenticationRetryCount(): Int {
    var priorResponse = priorResponse
    var retryCount = 0
    while (priorResponse != null) {
        if (priorResponse.code == 401 && priorResponse.request.header("Authorization") != null) {
            retryCount += 1
        }
        priorResponse = priorResponse.priorResponse
    }
    return retryCount
}

private const val API_HOST = "eum.https.gsmsv.site"
private const val API_PORT = 443

// 갱신 토큰이 거부돼도 401 인증 재시도가 반복되지 않게 제한한다.
private const val MAX_AUTHENTICATION_RETRIES = 1
