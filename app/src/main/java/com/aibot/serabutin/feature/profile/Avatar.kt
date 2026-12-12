package com.aibot.serabutin.feature.profile

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.UriImage

/**
 * Foto profil bulat; kalau belum ada foto, tampil inisial nama.
 * [containerColor]/[contentColor] bisa diganti agar inisial tetap terlihat di atas latar biru.
 */
@Composable
fun Avatar(
    name: String,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    localPhoto: Uri? = null,
    size: Int = 64,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    contentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(shape = CircleShape, color = containerColor, modifier = modifier.size(size.dp)) {
        Box(Modifier.fillMaxSize().clip(CircleShape), contentAlignment = Alignment.Center) {
            when {
                localPhoto != null -> UriImage(localPhoto, Modifier.fillMaxSize())
                !photoUrl.isNullOrBlank() -> RemoteImage(photoUrl, Modifier.fillMaxSize())
                else -> Text(
                    name.trim().split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" },
                    style = when {
                        size >= 80 -> MaterialTheme.typography.headlineMedium
                        size >= 56 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleSmall
                    },
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                )
            }
        }
    }
}
