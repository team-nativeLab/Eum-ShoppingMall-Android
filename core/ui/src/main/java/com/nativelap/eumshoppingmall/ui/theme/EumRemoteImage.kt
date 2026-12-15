package com.nativelap.eumshoppingmall.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import java.net.URI

private const val API_IMAGE_HOST = "eum.https.gsmsv.site"
private val imageClient = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()
private object EumImageLoaders {
    @Volatile private var sharedLoader: ImageLoader? = null

    fun get(context: android.content.Context): ImageLoader = sharedLoader ?: synchronized(this) {
        sharedLoader ?: ImageLoader.Builder(context.applicationContext)
            .components { add(OkHttpNetworkFetcherFactory(imageClient)) }
            .build()
            .also { sharedLoader = it }
    }
}

@Composable
fun EumRemoteImage(imageUrl: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    val safeImageUrl = imageUrl?.let(::validatedImageUrl)
    val appContext = LocalContext.current.applicationContext
    val imageLoader = EumImageLoaders.get(appContext)
    if (safeImageUrl == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    } else {
        AsyncImage(
            model = safeImageUrl,
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

private fun validatedImageUrl(candidate: String): String? = runCatching {
    val uri = URI(candidate)
    when {
        uri.isAbsolute && uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(API_IMAGE_HOST, ignoreCase = true) && uri.userInfo == null && uri.port in setOf(-1, 443) -> candidate

        !uri.isAbsolute && candidate.startsWith("/") -> "https://$API_IMAGE_HOST$candidate"

        else -> null
    }
}.getOrNull()
