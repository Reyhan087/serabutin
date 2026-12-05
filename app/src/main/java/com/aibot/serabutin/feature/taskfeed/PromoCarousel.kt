package com.aibot.serabutin.feature.taskfeed

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.ui.theme.Sky100
import com.aibot.serabutin.ui.theme.Sky50
import kotlinx.coroutines.delay

/**
 * Satu slide promosi. Foto diambil dari res/drawable-nodpi/[photo].webp.
 * Kalau file foto belum ada, slide tetap tampil dengan panel biru lembut (tidak crash).
 */
private data class PromoSlide(
    val title: String,
    val body: String,
    val cta: String,
    val photo: String,
)

private val SLIDES = listOf(
    PromoSlide("Butuh bantuan?", "Pasang tugas dan temukan penggarap yang sesuai.", "Pasang tugas", "promo_post_task"),
    PromoSlide("Punya keahlian?", "Ambil peluang tugas dan dapatkan penghasilan.", "Cari tugas", "promo_find_task"),
    PromoSlide("Pembayaran lebih aman", "Dana ditahan hingga pekerjaan disetujui.", "Pelajari lebih lanjut", "promo_safe_payment"),
)

private const val AUTO_SLIDE_MS = 5_000L

/**
 * Carousel promosi Beranda: geser horizontal, titik halaman mengikuti slide aktif,
 * auto-slide tiap 5 detik yang berhenti selama disentuh/digeser lalu mulai lagi dari awal.
 * HorizontalPager hanya menangkap gerakan horizontal, jadi scroll vertikal halaman tidak terganggu.
 */
@Composable
fun PromoCarousel(
    onPostTask: () -> Unit,
    onFindTasks: () -> Unit,
    onLearnMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState(pageCount = { SLIDES.size })
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val pressed by pager.interactionSource.collectIsPressedAsState()

    // Timer di-reset setiap kali halaman berganti atau pengguna menyentuh carousel.
    LaunchedEffect(pager.settledPage, dragged, pressed) {
        if (dragged || pressed) return@LaunchedEffect
        delay(AUTO_SLIDE_MS)
        pager.animateScrollToPage((pager.currentPage + 1) % SLIDES.size)
    }

    Column(modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = ScreenPadding),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val s = SLIDES[page]
            PromoCard(
                slide = s,
                onCta = when (page) {
                    0 -> onPostTask
                    1 -> onFindTasks
                    else -> onLearnMore
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        PagerDots(count = SLIDES.size, current = pager.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@SuppressLint("DiscouragedApi")
@Composable
private fun PromoCard(slide: PromoSlide, onCta: () -> Unit) {
    val context = LocalContext.current
    val photoId = remember(slide.photo) {
        context.resources.getIdentifier(slide.photo, "drawable", context.packageName)
    }
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(shape)
            .background(Sky50),
    ) {
        // Foto di sisi kanan, sekitar separuh lebar kartu.
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.52f),
        ) {
            if (photoId != 0) {
                Image(
                    painterResource(photoId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky50, Sky100))))
            }
        }
        // Overlay: biru lembut pekat di kiri, memudar ke foto. Menjaga teks tetap terbaca.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.00f to Sky50,
                        0.45f to Sky50,
                        0.62f to Sky50.copy(alpha = 0.75f),
                        0.80f to Sky50.copy(alpha = 0.0f),
                    ),
                ),
        )
        Column(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.62f)
                .padding(start = 20.dp, top = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(slide.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    slide.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onCta,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Text(slide.cta, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

/** Titik halaman: aktif = kapsul biru, lainnya titik abu muda. */
@Composable
internal fun PagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.semantics { contentDescription = "Slide ${current + 1} dari $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val active = i == current
            val width by animateDpAsState(if (active) 18.dp else 6.dp, label = "dotWidth")
            val color by animateColorAsState(
                if (active) MaterialTheme.colorScheme.primary else Color(0xFFD5DBE5),
                label = "dotColor",
            )
            Box(
                Modifier
                    .size(width = width, height = 6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

