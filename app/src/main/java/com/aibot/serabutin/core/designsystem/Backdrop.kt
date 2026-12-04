package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.R
import com.aibot.serabutin.ui.theme.Sky50

/**
 * Sistem latar abstrak yang bisa dipakai ulang.
 * Aset: res/drawable/bg_backdrop_gradient.xml, bg_shapes_top.xml, bg_shapes_bottom.xml (vector, ringan, offline).
 *
 * Latar atas digambar di root aktivitas (MainActivity) supaya menyambung sampai ke balik status bar.
 * Layar cukup memanggil [UseBackdrop] dengan gaya yang diinginkan; saat layar ditutup, latar kembali putih.
 */
enum class BackdropStyle {
    /** Putih polos (default untuk layar detail & form). */
    None,

    /** Beranda: gradasi + bentuk penuh di kanan atas. */
    Home,

    /** Versi halus untuk halaman tab lain: bentuk lebih kecil, dicerminkan ke kiri, lebih transparan. */
    Subtle,
}

object Backdrop {
    var style by mutableStateOf(BackdropStyle.None)

    /** Warna status bar yang menyambung dengan latar. */
    val statusBarColor: Color get() = if (style == BackdropStyle.None) Color.White else Sky50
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

/** Lapisan latar atas (gradasi + bentuk kanan atas). Dipanggil sekali di root, di belakang semua layar. */
@Composable
fun BoxScope.BackdropLayer() {
    when (Backdrop.style) {
        BackdropStyle.None -> Unit
        BackdropStyle.Home -> {
            Image(
                painterResource(R.drawable.bg_backdrop_gradient),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            Image(
                painterResource(R.drawable.bg_shapes_top),
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).width(260.dp),
            )
        }
        BackdropStyle.Subtle -> {
            Image(
                painterResource(R.drawable.bg_backdrop_gradient),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().alpha(0.7f),
            )
            // dicerminkan ke kiri & diperkecil supaya tidak terasa berulang
            Image(
                painterResource(R.drawable.bg_shapes_top),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-40).dp, y = (-30).dp)
                    .width(200.dp)
                    .scale(scaleX = -1f, scaleY = 1f)
                    .alpha(0.6f),
            )
        }
    }
}

/** Bentuk kanan bawah, dipasang di dalam layar (di atas bottom bar). */
@Composable
fun BoxScope.BackdropBottomShapes(modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.bg_shapes_bottom),
        contentDescription = null,
        modifier = modifier.align(Alignment.BottomEnd).width(240.dp),
    )
}

/** Wadah layar dengan bentuk kanan bawah di belakang konten. */
@Composable
fun BackdropBox(modifier: Modifier = Modifier, bottomShapes: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize()) {
        if (bottomShapes) BackdropBottomShapes()
        content()
    }
}

