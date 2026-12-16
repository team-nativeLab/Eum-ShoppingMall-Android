package com.nativelap.eumshoppingmall.core.network

import android.util.Log
import com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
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
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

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
        val requestBuilder = chain.request().newBuilder()
            .removeHeader("Authorization")
        if (NetworkClients.isAllowedTokenOrigin(configuredOrigin, requestUrl)) {
            tokenProvider.accessTokenSnapshot()?.let { snapshot ->
                requestBuilder.header("Authorization", "Bearer ${snapshot.token}")
                requestBuilder.tag(AuthenticatedSessionTag::class.java, AuthenticatedSessionTag(snapshot.generation))
            }
        }
        val request = requestBuilder.build()
        return chain.proceed(request)
    }
}

internal data class AuthenticatedSessionTag(val generation: Long)

internal fun tokenForSameSessionRetry(
    requestGeneration: Long,
    currentSnapshot: AccessTokenSnapshot?,
): String? = currentSnapshot?.takeIf { it.generation == requestGeneration }?.token

class AuthenticatedRetrofitFactory(
    private val baseUrl: String,
    private val json: Json,
    private val connectTimeoutMillis: Long,
    private val readTimeoutMillis: Long,
    private val writeTimeoutMillis: Long,
    private val refreshHandler: SessionRefreshHandler? = null,
) {
    fun create(tokenProvider: SessionTokenProvider, authenticator: Authenticator? = null): Retrofit {
        val sessionAuthenticator = authenticator ?: refreshHandler?.let { handler ->
            SessionTokenAuthenticator(tokenProvider, handler)
        }
        return NetworkClients.retrofit(
            baseUrl = baseUrl,
            client = NetworkClients.authenticatedOkHttp(
                baseUrl = baseUrl,
                tokenProvider = tokenProvider,
                connectTimeoutMillis = connectTimeoutMillis,
                readTimeoutMillis = readTimeoutMillis,
                writeTimeoutMillis = writeTimeoutMillis,
                authenticator = sessionAuthenticator,
            ),
            json = json,
        )
    }
}

class TokenRefreshAuthenticator(
    private val tokenStore: SecureTokenStore,
    private val authApi: ApiService,
    private val apiExecutor: ApiExecutor,
) : Authenticator {
    override fun authenticate(route: Route?, response: okhttp3.Response): okhttp3.Request? {
        if (response.authenticationRetryCount() >= MAX_AUTHENTICATION_RETRIES) return null
        if (response.request.url.encodedPath.contains("/app/auth/")) return null
        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ") ?: return null
        val requestGeneration = response.request.tag<AuthenticatedSessionTag>()?.generation ?: return null
        return SharedAuthenticatorRefreshLock.lock.withLock {
            val currentSnapshot = tokenStore.accessTokenSnapshot() ?: return null
            val currentToken = tokenForSameSessionRetry(requestGeneration, currentSnapshot) ?: return null
            if (currentToken != failedToken) return response.request.newBuilder().header("Authorization", "Bearer $currentToken").build()
            val refreshToken = runBlocking { tokenStore.refreshToken() } ?: return null
            try {
                val rotated = runBlocking { apiExecutor.execute { authApi.refresh(ApiRefreshRequest(refreshToken)) } }
                val now = System.currentTimeMillis()
                val saved = runBlocking {
                    tokenStore.saveRefreshedSession(
                        refreshToken,
                        com.nativelap.eumshoppingmall.core.session.SessionTokens(
                            rotated.accessToken,
                            now + rotated.expiresIn * 1000,
                            rotated.refreshToken,
                            now + rotated.refreshTokenExpiresIn * 1000,
                        ),
                    )
                }
                if (!saved) return null
                val refreshedSnapshot = tokenStore.accessTokenSnapshot()
                val retryToken = tokenForSameSessionRetry(requestGeneration, refreshedSnapshot) ?: return null
                response.request.newBuilder().header("Authorization", "Bearer $retryToken").build()
            } catch (exception: ApiException) {
                if (refreshFailureDisposition(exception.error) == RefreshFailureDisposition.INVALID_CREDENTIALS) {
                    runBlocking { tokenStore.clearIfRefreshTokenMatches(refreshToken) }
                }
                null
            }
        }
    }
}

internal class SessionTokenAuthenticator(
    private val tokenProvider: SessionTokenProvider,
    private val refreshHandler: SessionRefreshHandler,
) : Authenticator {
    override fun authenticate(route: Route?, response: okhttp3.Response): okhttp3.Request? {
        if (response.authenticationRetryCount() >= MAX_AUTHENTICATION_RETRIES) return null
        if (response.request.url.encodedPath.contains("/app/auth/")) return null
        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ") ?: return null
        val requestGeneration = response.request.tag<AuthenticatedSessionTag>()?.generation ?: return null
        return SharedAuthenticatorRefreshLock.lock.withLock {
            val currentToken = tokenForSameSessionRetry(requestGeneration, tokenProvider.accessTokenSnapshot()) ?: return null
            currentToken.takeIf { it != failedToken }?.let { token ->
                return response.request.newBuilder().header("Authorization", "Bearer $token").build()
            }
            try {
                if (runBlocking { refreshHandler.refreshSession() }) {
                    tokenForSameSessionRetry(requestGeneration, tokenProvider.accessTokenSnapshot())?.let { token ->
                        response.request.newBuilder().header("Authorization", "Bearer $token").build()
                    }
                } else {
                    null
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }
}

private object SharedAuthenticatorRefreshLock {
    val lock = ReentrantLock()
}

enum class RefreshFailureDisposition { INVALID_CREDENTIALS, TRANSIENT }

fun refreshFailureDisposition(error: ApiError): RefreshFailureDisposition = if (error.httpStatus == 401 && error.code in setOf("UNAUTHORIZED", "TOKEN_EXPIRED")) {
    RefreshFailureDisposition.INVALID_CREDENTIALS
} else {
    RefreshFailureDisposition.TRANSIENT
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
