package com.aibot.serabutin.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.aibot.serabutin.R
import kotlin.math.exp

// Tipografi bergaya iOS dengan font Inter (lisensi OFL, lihat licenses/Inter-OFL.txt).
// Ukuran mengikuti skala Dynamic Type iOS: Large Title 34, Title 28/22/20,
// Headline 17 semibold, Body 17, Subheadline 15, Footnote 13, Caption 12/11.

/** Inter untuk teks biasa (di bawah 20sp). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** Inter Display untuk judul besar (20sp ke atas), hurufnya lebih rapat dan tajam seperti SF Pro Display. */
val InterDisplay = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_display_semibold, FontWeight.SemiBold),
    Font(R.font.inter_display_bold, FontWeight.Bold),
)

/**
 * Jarak antarhuruf dinamis rekomendasi Inter: makin besar huruf, makin rapat.
 * Hasilnya mirip tracking SF Pro di iOS.
 */
private fun tracking(size: Float) = (-0.0223f + 0.185f * exp(-0.1745f * size)) * size

private fun style(size: Float, line: Float, weight: FontWeight): TextStyle = TextStyle(
    fontFamily = if (size >= 20f) InterDisplay else Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking(size).sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

val Typography = Typography(
    // Large Title & variannya
    displayLarge = style(40f, 48f, FontWeight.Bold),
    displayMedium = style(34f, 41f, FontWeight.Bold),     // iOS Large Title
    displaySmall = style(30f, 36f, FontWeight.Bold),
    // Title 1 / Title 2
    headlineLarge = style(28f, 34f, FontWeight.SemiBold), // iOS Title 1
    headlineMedium = style(24f, 30f, FontWeight.SemiBold),
    headlineSmall = style(22f, 28f, FontWeight.SemiBold), // iOS Title 2
    // Title 3 / Headline / Subheadline tebal
    titleLarge = style(20f, 25f, FontWeight.SemiBold),    // iOS Title 3
    titleMedium = style(17f, 22f, FontWeight.SemiBold),   // iOS Headline
    titleSmall = style(15f, 20f, FontWeight.Medium),
    // Body / Subheadline / Footnote
    bodyLarge = style(16f, 22f, FontWeight.Normal),       // Body (16 agar pas di layar Android)
    bodyMedium = style(15f, 20f, FontWeight.Normal),      // iOS Subheadline
    bodySmall = style(13f, 18f, FontWeight.Normal),       // iOS Footnote
    // Tombol, chip, caption
    labelLarge = style(15f, 20f, FontWeight.Medium),      // teks tombol
    labelMedium = style(12f, 16f, FontWeight.Medium),     // iOS Caption 1
    labelSmall = style(11f, 13f, FontWeight.Medium),      // iOS Caption 2
)
