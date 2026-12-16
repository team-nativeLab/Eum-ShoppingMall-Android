package com.nativelap.eumshoppingmall.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidKeystoreTokenStore(context: Context) : SecureTokenStore {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    private val mutableHasSession = MutableStateFlow(readSessionTokens()?.hasValidRefreshToken(System.currentTimeMillis()) == true)

    override val hasSession: StateFlow<Boolean> = mutableHasSession

    override fun accessToken(): String? = synchronized(lock) { validSessionTokens()?.accessToken }

    override fun hasValidSession(): Boolean = synchronized(lock) { validSessionTokens() != null }

    override fun publishSessionState(isActive: Boolean) {
        mutableHasSession.value = isActive
    }

    override suspend fun refreshToken(): String? = synchronized(lock) { validSessionTokens()?.refreshToken }

    override suspend fun saveAccessToken(token: String) {
        synchronized(lock) {
            check(preferences.edit().putString(ACCESS_TOKEN, encrypt(token)).commit())
            mutableHasSession.value = true
        }
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val expiresAt = Long.MAX_VALUE
        saveSession(SessionTokens(accessToken, expiresAt, refreshToken, expiresAt))
    }

    override suspend fun saveSession(tokens: SessionTokens) {
        val nowEpochMillis = System.currentTimeMillis()
        require(tokens.accessTokenExpiresAtEpochMillis > nowEpochMillis)
        require(tokens.hasValidRefreshToken(nowEpochMillis))
        synchronized(lock) {
            val editor = preferences.edit()
                .putString(ACCESS_TOKEN, encrypt(tokens.accessToken))
                .putString(ACCESS_TOKEN_EXPIRES_AT, encrypt(tokens.accessTokenExpiresAtEpochMillis.toString()))
                .putString(REFRESH_TOKEN, encrypt(tokens.refreshToken))
                .putString(REFRESH_TOKEN_EXPIRES_AT, encrypt(tokens.refreshTokenExpiresAtEpochMillis.toString()))
            check(editor.commit())
            mutableHasSession.value = true
        }
    }

    override suspend fun clear() {
        synchronized(lock) {
            clearTokenPersistence(
                clearPreferences = { preferences.edit().clear().commit() },
                invalidateKey = {
                    if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
                    check(!keyStore.containsAlias(KEY_ALIAS)) { "Unable to invalidate secure token key" }
                },
                onCleared = { mutableHasSession.value = false },
            )
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return listOf(cipher.iv, encrypted).joinToString(SEPARATOR) { Base64.encodeToString(it, Base64.NO_WRAP) }
    }

    private fun decrypt(value: String?): String? {
        if (value == null) return null
        return runCatching {
            val parts = value.split(SEPARATOR)
            require(parts.size == 2)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_LENGTH_BITS, Base64.decode(parts[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrElse {
            preferences.edit().clear().commit()
            null
        }
    }

    private fun readSessionTokens(): SessionTokens? {
        val accessToken = decrypt(preferences.getString(ACCESS_TOKEN, null)) ?: return null
        val accessTokenExpiresAt = decrypt(preferences.getString(ACCESS_TOKEN_EXPIRES_AT, null))?.toLongOrNull() ?: return null
        val refreshToken = decrypt(preferences.getString(REFRESH_TOKEN, null)) ?: return null
        val refreshTokenExpiresAt = decrypt(preferences.getString(REFRESH_TOKEN_EXPIRES_AT, null))?.toLongOrNull() ?: return null
        return SessionTokens(accessToken, accessTokenExpiresAt, refreshToken, refreshTokenExpiresAt)
    }

    private fun validSessionTokens(): SessionTokens? {
        val tokens = readSessionTokens()
        if (tokens?.hasValidRefreshToken(System.currentTimeMillis()) != true) {
            mutableHasSession.value = false
            return null
        }
        return tokens
    }

    private fun secretKey(): SecretKey {
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }

    private companion object {
        const val ACCESS_TOKEN = "access_token"
        const val ACCESS_TOKEN_EXPIRES_AT = "access_token_expires_at"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "eum_session_tokens_v1"
        const val PREFERENCES_NAME = "secure_session_tokens"
        const val REFRESH_TOKEN = "refresh_token"
        const val REFRESH_TOKEN_EXPIRES_AT = "refresh_token_expires_at"
        const val SEPARATOR = "."
        const val TAG_LENGTH_BITS = 128
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val lock = Any()
    }
}
