package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.aibot.serabutin.R

/**
 * Latar halaman yang bisa dipakai ulang: off-white (#F5F8FC) dengan sentuhan biru sangat halus di atas.
 * Aset: res/drawable/bg_backdrop_gradient.xml (gradasi native, tanpa bentuk dekoratif).
 *
 * Digambar di root aktivitas supaya menyambung sampai ke balik status bar.
 * Layar cukup memanggil [UseBackdrop]; saat layar ditutup, latar kembali polos.
 */
enum class BackdropStyle {
    /** Off-white polos (layar detail & form). */
    None,

    /** Beranda: sentuhan biru di atas. */
    Home,

    /** Halaman tab lain: sentuhan biru lebih tipis. */
    Subtle,

    /** Beranda baru: status bar biru utama, menyambung dengan header biru Beranda. */
    HomeBrand,
}

object Backdrop {
    var style by mutableStateOf(BackdropStyle.None)
}

/** Pasang gaya latar selama layar ini tampil. */
@Composable
fun UseBackdrop(style: BackdropStyle) {
    DisposableEffect(style) {
        Backdrop.style = style
        // Hanya reset kalau belum diganti layar lain (urutan masuk/keluar layar bisa tumpang tindih).
        onDispose { if (Backdrop.style == style) Backdrop.style = BackdropStyle.None }
    }
}

/** Lapisan latar, dipanggil sekali di root di belakang semua layar. */
@Composable
fun BoxScope.BackdropLayer() {
    val alpha = when (Backdrop.style) {
        BackdropStyle.None -> return
        BackdropStyle.Home -> 1f
        BackdropStyle.Subtle -> 0.55f
        BackdropStyle.HomeBrand -> {
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.primary),
            )
            return
        }
    }
    Image(
        painterResource(R.drawable.bg_backdrop_gradient),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize().alpha(alpha),
    )
}
