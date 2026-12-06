package com.aibot.serabutin.feature.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.R
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class StartDestination { LOGIN, COMPLETE_PROFILE, MAIN, ADMIN }

/**
 * Tujuan setelah ada sesi login. Akun admin selalu ke konsol admin (tidak memakai app pengguna),
 * akun yang belum isi profil ke Lengkapi Profil, sisanya ke Beranda.
 */
suspend fun destinationFor(uid: String): StartDestination = when {
    AppContainer.adminRepository.isAdmin(uid) -> StartDestination.ADMIN
    runCatching { AppContainer.userRepository.getUser(uid) }.getOrNull() == null -> StartDestination.COMPLETE_PROFILE
    else -> StartDestination.MAIN
}

/** S-01 Splash: cek sesi login, lalu arahkan ke layar yang sesuai. */
class SplashViewModel : ViewModel() {
    private val _destination = MutableStateFlow<StartDestination?>(null)
    val destination: StateFlow<StartDestination?> = _destination

    init {
        viewModelScope.launch {
            val uid = AppContainer.authRepository.currentUid
            _destination.value = if (uid == null) StartDestination.LOGIN else destinationFor(uid)
        }
    }
}

/**
 * Batas kanan tiap huruf "Serabut.in" di gambar logo_wordmark (0..1, dari kiri).
 * Dihitung dari celah kolom transparan di gambar; dipakai supaya teks muncul per huruf seperti diketik.
 */
private val LETTER_EDGES = floatArrayOf(0.1292f, 0.2514f, 0.3361f, 0.4458f, 0.5819f, 0.7f, 0.7806f, 0.8278f, 0.875f, 1f)

/**
 * Splash: logo S muncul (fade + membesar), lalu tulisan "Serabut.in" diketik dari kiri ke kanan
 * dengan kursor berkedip, lalu kilau menyapu logo dan tulisan. Pindah layar setelah animasi selesai
 * dan pengecekan sesi sudah ada hasilnya.
 */
@Composable
fun SplashScreen(onDecided: (StartDestination) -> Unit, viewModel: SplashViewModel = viewModel()) {
    val destination by viewModel.destination.collectAsState()
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.86f) }
    val shine = remember { Animatable(-1f) }          // -1 = di luar kiri, 2 = sudah lewat kanan
    var typed by remember { mutableFloatStateOf(0f) } // bagian tulisan yang sudah tampil (0..1)
    var caretOn by remember { mutableStateOf(false) }
    var animationDone by remember { mutableStateOf(false) }
    val caretColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing)) }
        scale.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
        // Mengetik: satu huruf tiap 110 ms, kursor menyala selama mengetik.
        caretOn = true
        delay(180)
        for (edge in LETTER_EDGES) {
            typed = edge
            delay(110)
        }
        // Kursor berkedip dua kali lalu hilang, bersamaan dengan kilau mulai menyapu.
        launch {
            repeat(2) { caretOn = false; delay(160); caretOn = true; delay(160) }
            caretOn = false
        }
        shine.animateTo(2f, tween(durationMillis = 1200, easing = LinearEasing))
        delay(350)
        animationDone = true
    }
    LaunchedEffect(destination, animationDone) {
        val target = destination
        if (animationDone && target != null) onDecided(target)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .graphicsLayer {
                    // Offscreen supaya kilau hanya tergambar di atas piksel logo dan tulisan.
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val p = shine.value
                    if (p > -1f && p < 2f) {
                        val band = size.width * 0.35f
                        val x = size.width * p
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0f)),
                                start = Offset(x - band, 0f),
                                end = Offset(x, size.height * 0.6f),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mark),
                contentDescription = null,
                modifier = Modifier.width(132.dp).graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
            Image(
                painter = painterResource(R.drawable.logo_wordmark),
                contentDescription = "Serabut.in",
                modifier = Modifier.width(200.dp).drawWithContent {
                    val right = size.width * typed
                    clipRect(right = right) { this@drawWithContent.drawContent() }
                    if (caretOn) {
                        val w = 2.5.dp.toPx()
                        drawRect(caretColor, topLeft = Offset(right + 3.dp.toPx(), 0f), size = Size(w, size.height))
                    }
                },
            )
        }
    }
}
