package com.aibot.serabutin.core.designsystem

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pratinjau foto dari galeri (dikecilkan dulu supaya ringan). */
@Composable
fun UriImage(uri: Uri, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = AppContainer.cloudinaryUploader.compress(uri, maxSide = 600, quality = 70)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier) {
        bitmap?.let { Image(it, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize()) }
    }
}

/** Tampilkan foto dari teks Base64 (KTP/selfie di panel Admin). */
@Composable
fun Base64Image(data: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Fit) {
    val bitmap by produceState<ImageBitmap?>(null, data) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(data!!, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) Image(b, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
        else Text(if (data == null) "Tidak ada foto" else "Memuat...")
    }
}
