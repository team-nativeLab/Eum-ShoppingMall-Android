package com.nativelap.eumshoppingmall.ui.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kakao.sdk.user.UserApiClient
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class SocialCredentialProvider(
    private val googleServerClientId: String,
    private val kakaoNativeAppKey: String,
) {
    fun isAvailable(provider: String): Boolean = when (provider.lowercase()) {
        "google" -> googleServerClientId.isNotBlank()
        "kakao" -> kakaoNativeAppKey.isNotBlank()
        else -> false
    }

    suspend fun tokenFor(provider: String, activity: Activity): String? = when (provider.lowercase()) {
        "google" -> googleIdToken(activity)
        "kakao" -> kakaoAccessToken(activity)
        else -> null
    }

    private suspend fun googleIdToken(activity: Activity): String? {
        if (googleServerClientId.isBlank()) return null
        val option = GetSignInWithGoogleOption.Builder(googleServerClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential as? CustomCredential ?: return null
        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) return null
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }

    private suspend fun kakaoAccessToken(context: Context): String? = suspendCancellableCoroutine { continuation ->
        if (kakaoNativeAppKey.isBlank()) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        val callback: (com.kakao.sdk.auth.model.OAuthToken?, Throwable?) -> Unit = { token, failure ->
            if (continuation.isActive) {
                if (failure != null) continuation.resume(null) else continuation.resume(token?.accessToken)
            }
        }
        if (UserApiClient.instance.isKakaoTalkLoginAvailable(context)) {
            UserApiClient.instance.loginWithKakaoTalk(context, callback = callback)
        } else {
            UserApiClient.instance.loginWithKakaoAccount(context, callback = callback)
        }
    }
}

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
