package com.aibot.serabutin.feature.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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

enum class StartDestination { LOGIN, COMPLETE_PROFILE, MAIN }

/** S-01 Splash: cek sesi login, lalu arahkan ke layar yang sesuai. */
class SplashViewModel : ViewModel() {
    private val _destination = MutableStateFlow<StartDestination?>(null)
    val destination: StateFlow<StartDestination?> = _destination

    init {
        viewModelScope.launch {
            val uid = AppContainer.authRepository.currentUid
            _destination.value = when {
                uid == null -> StartDestination.LOGIN
                runCatching { AppContainer.userRepository.getUser(uid) }.getOrNull() == null ->
                    StartDestination.COMPLETE_PROFILE
                else -> StartDestination.MAIN
            }
        }
    }
}

/**
 * Splash hanya tampil sekali saat aplikasi dibuka (rute awal NavHost).
 * Logo muncul dengan fade-in + scale-up, lalu pindah ke tujuan begitu
 * animasi selesai dan pengecekan sesi sudah ada hasilnya.
 */
@Composable
fun SplashScreen(onDecided: (StartDestination) -> Unit, viewModel: SplashViewModel = viewModel()) {
    val destination by viewModel.destination.collectAsState()
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.86f) }
    // Posisi kilau: -1 = di luar kiri logo, 2 = sudah lewat kanan.
    val shine = remember { Animatable(-1f) }
    var animationDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing)) }
        scale.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
        delay(150)
        shine.animateTo(2f, tween(durationMillis = 1300, easing = FastOutSlowInEasing))
        delay(500)
        animationDone = true
    }
    LaunchedEffect(destination, animationDone) {
        val target = destination
        if (animationDone && target != null) onDecided(target)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.splash_logo),
            contentDescription = "Serabut.in",
            modifier = Modifier
                .width(220.dp)
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                    // Offscreen supaya kilau hanya tergambar di atas piksel logo.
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
                                colors = listOf(
                                    Color.White.copy(alpha = 0f),
                                    Color.White.copy(alpha = 0.75f),
                                    Color.White.copy(alpha = 0f),
                                ),
                                start = Offset(x - band, 0f),
                                end = Offset(x, size.height * 0.6f),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        )
    }
}
