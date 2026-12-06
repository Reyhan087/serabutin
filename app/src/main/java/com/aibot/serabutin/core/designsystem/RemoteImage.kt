package com.aibot.serabutin.core.designsystem

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import com.aibot.serabutin.ui.theme.SurfaceMuted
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

/** Cache foto di memori, dibatasi 1/8 memori aplikasi (dihitung per byte, bukan per jumlah foto). */
private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
}

/** Sisi terpanjang foto setelah diperkecil. Cukup tajam untuk layar HP, jauh lebih ringan dari foto kamera asli. */
private const val MAX_SIDE = 1080

/**
 * Foto Cloudinary diminta langsung dalam ukuran kecil (c_limit,w_1080,q_auto), jadi unduhan jauh lebih kecil.
 * URL lain dibiarkan apa adanya.
 */
private fun sized(url: String): String =
    if (url.contains("res.cloudinary.com") && url.contains("/upload/") && !url.contains("/upload/c_limit"))
        url.replaceFirst("/upload/", "/upload/c_limit,w_$MAX_SIDE,q_auto/")
    else url

/** Decode dengan inSampleSize supaya foto 12 MP tidak dimuat penuh ke memori (penyebab utama patah-patah saat digulir). */
private fun decodeScaled(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.also { it.prepareToDraw() }
}

/**
 * Tampilkan foto dari URL (misalnya Cloudinary) tanpa library tambahan.
 * Foto diperkecil saat diunduh dan di-decode, lalu di-cache di memori supaya tidak diunduh ulang saat digulir.
 * Selama memuat hanya tampil kotak abu lembut (tanpa animasi berputar) supaya ringan.
 */
@Composable
fun RemoteImage(url: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val result by produceState<Result<Bitmap>?>(initialValue = cache.get(url)?.let { Result.success(it) }, url) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(Request.Builder().url(sized(url)).build()).execute().use { res ->
                    check(res.isSuccessful) { "HTTP ${res.code}" }
                    val bytes = res.body!!.bytes()
                    decodeScaled(bytes)!!.also { cache.put(url, it) }
                }
            }
        }
    }
    val r = result
    when {
        r == null -> Box(modifier.background(SurfaceMuted))
        r.isSuccess -> Image(r.getOrThrow().asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = contentScale)
        else -> Box(modifier.background(SurfaceMuted), contentAlignment = Alignment.Center) {
            Text("Foto gagal dimuat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
