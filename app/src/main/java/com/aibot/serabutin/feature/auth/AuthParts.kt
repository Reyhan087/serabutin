package com.aibot.serabutin.feature.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.ui.theme.Blue40
import com.aibot.serabutin.ui.theme.Blue60
import com.aibot.serabutin.ui.theme.Sky100

/**
 * Tiga lapis gelombang di bawah layar Masuk: biru muda, biru sedang, lalu biru utama paling bawah.
 * Gelombang naik ke kanan; area biru utama menampung teks persetujuan dan tautan Daftar.
 */
@Composable
fun AuthWaves(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun wave(startY: Float, endY: Float, c1: Float, c2: Float): Path = Path().apply {
            moveTo(0f, h * startY)
            cubicTo(w * 0.35f, h * c1, w * 0.6f, h * c2, w, h * endY)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        // Lapis biru utama dimulai cukup tinggi supaya teks di dalamnya tidak menempel ke garis gelombang.
        drawPath(wave(0.20f, 0.00f, 0.32f, 0.00f), Sky100)
        drawPath(wave(0.32f, 0.10f, 0.44f, 0.12f), Blue60.copy(alpha = 0.55f))
        drawPath(wave(0.42f, 0.20f, 0.52f, 0.24f), Blue40)
    }
}

/** Kolom isian bergaris bawah: label kecil di atas, tombol hapus saat terisi. */
@Composable
fun UnderlineField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    required: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            if (required) "$label *" else label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            trailingIcon = if (value.isNotEmpty()) {
                {
                    IconButton(onClick = { onChange("") }) {
                        Icon(Icons.Outlined.Cancel, contentDescription = "Hapus isian", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else null,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 0.dp),
        )
    }
}
