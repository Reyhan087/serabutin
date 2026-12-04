package com.aibot.serabutin.core.designsystem

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private val client = OkHttpClient()
private val cache = LruCache<String, Bitmap>(30)

/**
 * Tampilkan foto dari URL (misalnya Cloudinary) tanpa library tambahan.
 * Foto di-cache di memori supaya tidak diunduh ulang saat layar digulir.
 */
@Composable
fun RemoteImage(url: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val result by produceState<Result<Bitmap>?>(initialValue = cache.get(url)?.let { Result.success(it) }, url) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(Request.Builder().url(url).build()).execute().use { res ->
                    check(res.isSuccessful) { "HTTP ${res.code}" }
                    val bytes = res.body!!.bytes()
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)!!.also { cache.put(url, it) }
                }
            }
        }
    }
    val r = result
    when {
        r == null -> Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        r.isSuccess -> Image(r.getOrThrow().asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = contentScale)
        else -> Box(modifier, contentAlignment = Alignment.Center) { Text("Foto gagal dimuat") }
    }
}
