package com.nativelap.eumshoppingmall.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Keystore AES-GCM protected token bundle. The in-memory access token is never logged. */
class AndroidSecureTokenStore(context: Context) : SecureTokenStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val current = AtomicReference<SessionTokens?>(readTokens())
    private val mutableHasSession = MutableStateFlow(hasValidSession())

    override val hasSession: StateFlow<Boolean> = mutableHasSession

    override fun publishSessionState(isActive: Boolean) {
        mutableHasSession.value = isActive
        if (!isActive) current.set(null)
    }

    override fun accessToken(): String? = current.get()?.takeIf { it.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis() }?.accessToken

    override fun hasValidSession(): Boolean = current.get()?.refreshTokenExpiresAtEpochMillis?.let { it > System.currentTimeMillis() } == true

    override suspend fun refreshToken(): String? = current.get()?.takeIf {
        it.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis()
    }?.refreshToken

    override suspend fun saveAccessToken(token: String) {
        val old = current.get() ?: return
        saveSession(old.copy(accessToken = token))
    }

    override suspend fun saveSession(tokens: SessionTokens) {
        val bytes = ByteBuffer.allocate(20 + tokens.accessToken.toByteArray().size + tokens.refreshToken.toByteArray().size)
            .putLong(tokens.accessTokenExpiresAtEpochMillis)
            .putLong(tokens.refreshTokenExpiresAtEpochMillis)
            .putInt(tokens.accessToken.toByteArray().size)
            .put(tokens.accessToken.toByteArray())
            .put(tokens.refreshToken.toByteArray())
            .array()
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encrypted = cipher.doFinal(bytes)
        val packed = ByteBuffer.allocate(cipher.iv.size + encrypted.size).put(cipher.iv).put(encrypted).array()
        check(preferences.edit().putString(TOKEN_BUNDLE, Base64.encodeToString(packed, Base64.NO_WRAP)).commit())
        current.set(tokens)
        mutableHasSession.value = true
        bytes.fill(0)
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val expiry = Long.MAX_VALUE
        saveSession(SessionTokens(accessToken, expiry, refreshToken, expiry))
    }

    override suspend fun clear() {
        preferences.edit().remove(TOKEN_BUNDLE).commit()
        current.set(null)
        mutableHasSession.value = false
    }

    private fun readTokens(): SessionTokens? = runCatching {
        val packed = preferences.getString(TOKEN_BUNDLE, null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return null
        val buffer = ByteBuffer.wrap(packed)
        val iv = ByteArray(GCM_IV_BYTES).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val clear = Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, iv))
            doFinal(encrypted)
        }
        val tokens = ByteBuffer.wrap(clear)
        val accessExpiry = tokens.long
        val refreshExpiry = tokens.long
        val accessLength = tokens.int
        require(accessLength in 1..tokens.remaining())
        val access = ByteArray(accessLength).also(tokens::get).toString(Charsets.UTF_8)
        val refresh = ByteArray(tokens.remaining()).also(tokens::get).toString(Charsets.UTF_8)
        SessionTokens(access, accessExpiry, refresh, refreshExpiry).takeIf {
            it.refreshTokenExpiresAtEpochMillis > System.currentTimeMillis()
        }
    }.getOrNull() ?: run {
        preferences.edit().remove(TOKEN_BUNDLE).commit()
        null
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
