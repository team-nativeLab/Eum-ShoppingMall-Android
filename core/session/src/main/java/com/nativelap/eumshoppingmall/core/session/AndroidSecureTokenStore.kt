package com.nativelap.eumshoppingmall.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidSecureTokenStore(context: Context) : SecureTokenStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val current = AtomicReference<SessionTokens?>(readTokens())
    private val sessionGeneration = AtomicLong(if (current.get() == null) 0L else 1L)
    private val mutableSessionState = MutableStateFlow(current.get()?.refreshTokenExpiresAtEpochMillis?.let { it > System.currentTimeMillis() } == true)
    private val mutationMutex = Mutex()
    override val hasSession: StateFlow<Boolean> = mutableSessionState
    override fun publishSessionState(isActive: Boolean) {
        mutableSessionState.value = isActive
    }

    // Keep the expired value long enough for OkHttp's 401 authenticator to rotate the session.
    override fun accessToken(): String? = current.get()?.accessToken

    override fun hasValidSession(): Boolean = current.get()?.refreshTokenExpiresAtEpochMillis?.let { it > System.currentTimeMillis() } == true

    override suspend fun saveAccessToken(token: String) {
        val existing = current.get() ?: return
        saveSession(existing.copy(accessToken = token))
    }

    override fun accessTokenSnapshot(): AccessTokenSnapshot? = synchronized(current) {
        current.get()?.let { AccessTokenSnapshot(it.accessToken, sessionGeneration.get()) }
    }

    override suspend fun refreshToken(): String? = current.get()
        ?.takeIf { it.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis() }?.refreshToken

    override suspend fun saveSession(tokens: SessionTokens) {
        mutationMutex.withLock { persistSession(tokens, advanceGeneration = true) }
    }

    override suspend fun saveRefreshedSession(expectedRefreshToken: String, tokens: SessionTokens): Boolean = mutationMutex.withLock {
        persistRefreshedSessionIfCurrent(current, expectedRefreshToken, tokens) {
            persistSession(tokens, advanceGeneration = false)
        }
    }

    private fun persistSession(tokens: SessionTokens, advanceGeneration: Boolean) {
        var accessBytes: ByteArray? = null
        var refreshBytes: ByteArray? = null
        var clearBytes: ByteArray? = null
        var encryptedBytes: ByteArray? = null
        var packedBytes: ByteArray? = null
        try {
            val accessTokenBytes = tokens.accessToken.toByteArray(Charsets.UTF_8).also { accessBytes = it }
            val refreshTokenBytes = tokens.refreshToken.toByteArray(Charsets.UTF_8).also { refreshBytes = it }
            clearBytes = ByteBuffer.allocate(20 + accessTokenBytes.size + refreshTokenBytes.size)
                .putLong(tokens.accessTokenExpiresAtEpochMillis)
                .putLong(tokens.refreshTokenExpiresAtEpochMillis)
                .putInt(accessTokenBytes.size)
                .put(accessTokenBytes)
                .put(refreshTokenBytes)
                .array()
            val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
            val serializedTokens = checkNotNull(clearBytes)
            encryptedBytes = cipher.doFinal(serializedTokens)
            val encryptedTokenBytes = checkNotNull(encryptedBytes)
            packedBytes = ByteBuffer.allocate(cipher.iv.size + encryptedTokenBytes.size).put(cipher.iv).put(encryptedTokenBytes).array()
            commitOrRevokeTokens(
                commit = { preferences.edit().putString(TOKEN_BUNDLE, Base64.encodeToString(packedBytes, Base64.NO_WRAP)).commit() },
                invalidateKey = ::invalidateEncryptionKey,
                revokeInMemory = {
                    synchronized(current) {
                        current.set(null)
                        mutableSessionState.value = false
                        sessionGeneration.incrementAndGet()
                    }
                },
                onCommitted = {
                    synchronized(current) {
                        current.set(tokens)
                        mutableSessionState.value = tokens.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis()
                        if (advanceGeneration) sessionGeneration.incrementAndGet()
                    }
                },
            )
        } finally {
            accessBytes?.fill(0)
            refreshBytes?.fill(0)
            clearBytes?.fill(0)
            encryptedBytes?.fill(0)
            packedBytes?.fill(0)
        }
    }

    override suspend fun takeSessionIfGenerationMatches(generation: Long): SessionTokens? = mutationMutex.withLock {
        if (sessionGeneration.get() != generation) return@withLock null
        val tokens = current.get() ?: return@withLock null
        clearLocked()
        tokens
    }

    override suspend fun clear() = mutationMutex.withLock {
        clearLocked()
    }

    override suspend fun clearIfRefreshTokenMatches(expectedRefreshToken: String): Boolean = mutationMutex.withLock {
        if (current.get()?.refreshToken != expectedRefreshToken) return@withLock false
        clearLocked()
        true
    }

    private fun clearLocked() {
        invalidateSessionBeforePersistedClear(current, mutableSessionState, {
            preferences.edit().remove(TOKEN_BUNDLE).commit()
        }, ::invalidateEncryptionKey) { sessionGeneration.incrementAndGet() }
    }

    private fun invalidateEncryptionKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.deleteEntry(KEY_ALIAS)
    }

    private fun readTokens(): SessionTokens? {
        val encoded = preferences.getString(TOKEN_BUNDLE, null) ?: return null
        var packedBytes: ByteArray? = null
        var ivBytes: ByteArray? = null
        var ciphertextBytes: ByteArray? = null
        var clearBytes: ByteArray? = null
        var accessBytes: ByteArray? = null
        var refreshBytes: ByteArray? = null
        return try {
            packedBytes = Base64.decode(encoded, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(packedBytes)
            ivBytes = ByteArray(GCM_IV_BYTES).also(buffer::get)
            ciphertextBytes = ByteArray(buffer.remaining()).also(buffer::get)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, ivBytes))
            clearBytes = cipher.doFinal(ciphertextBytes)
            val tokens = ByteBuffer.wrap(clearBytes)
            val accessExpiry = tokens.long
            val refreshExpiry = tokens.long
            val accessSize = tokens.int
            require(accessSize > 0 && accessSize <= tokens.remaining())
            accessBytes = ByteArray(accessSize).also(tokens::get)
            refreshBytes = ByteArray(tokens.remaining()).also(tokens::get)
            val access = checkNotNull(accessBytes).toString(Charsets.UTF_8)
            val refresh = checkNotNull(refreshBytes).toString(Charsets.UTF_8)
            SessionTokens(access, accessExpiry, refresh, refreshExpiry).takeIf {
                it.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis()
            }
        } catch (_: Exception) {
            preferences.edit().remove(TOKEN_BUNDLE).commit()
            null
        } finally {
            packedBytes?.fill(0)
            ivBytes?.fill(0)
            ciphertextBytes?.fill(0)
            clearBytes?.fill(0)
            accessBytes?.fill(0)
            refreshBytes?.fill(0)
        }
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }

    private fun invalidateKey() {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
            deleteEntry(KEY_ALIAS)
        }
    }

    private companion object {
        const val PREFERENCES = "secure_session"
        const val TOKEN_BUNDLE = "encrypted_tokens"
        const val KEY_ALIAS = "eum_session_aes_gcm"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}

internal fun commitOrRevokeTokens(
    commit: () -> Boolean,
    invalidateKey: () -> Unit,
    revokeInMemory: () -> Unit,
    onCommitted: () -> Unit = {},
) {
    val commitFailure = try {
        if (commit()) {
            onCommitted()
            return
        }
        null
    } catch (failure: Exception) {
        failure
    }
    try {
        invalidateKey()
    } catch (failure: Exception) {
        commitFailure?.let(failure::addSuppressed)
        throw IllegalStateException("Token persistence failed and the encryption key could not be invalidated", failure)
    }
    revokeInMemory()
    throw IllegalStateException("Token persistence failed; the encryption key was invalidated", commitFailure)
}

internal fun invalidateSessionBeforePersistedClear(
    current: AtomicReference<SessionTokens?>,
    sessionState: MutableStateFlow<Boolean>,
    removePersistedTokens: () -> Boolean,
    invalidateKey: () -> Unit,
    advanceGeneration: () -> Unit = {},
) {
    synchronized(current) {
        current.set(null)
        sessionState.value = false
        advanceGeneration()
        try {
            check(removePersistedTokens()) { "Failed to remove persisted session tokens" }
        } catch (failure: Exception) {
            try {
                invalidateKey()
            } catch (keyFailure: Exception) {
                failure.addSuppressed(keyFailure)
            }
            throw failure
        }
    }
}

internal fun persistRefreshedSessionIfCurrent(
    current: AtomicReference<SessionTokens?>,
    expectedRefreshToken: String,
    newTokens: SessionTokens,
    persist: (SessionTokens) -> Unit,
): Boolean = synchronized(current) {
    if (current.get()?.refreshToken != expectedRefreshToken) return@synchronized false
    persist(newTokens)
    true
}
