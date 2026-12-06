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

/**
 * Skala huruf ringkas bergaya Apple (lihat DESIGN.md):
 * judul Medium (500), isi Regular (400), tombol Medium. SemiBold/Bold tidak dipakai di skala ini.
 */
val Typography = Typography(
    displayLarge = style(34f, 41f, FontWeight.Medium),
    displayMedium = style(30f, 36f, FontWeight.Medium),
    displaySmall = style(26f, 32f, FontWeight.Medium),
    headlineLarge = style(26f, 32f, FontWeight.Medium),
    headlineMedium = style(22f, 28f, FontWeight.Medium),   // judul halaman
    headlineSmall = style(20f, 26f, FontWeight.Medium),
    titleLarge = style(17f, 22f, FontWeight.Medium),       // judul bagian
    titleMedium = style(16f, 21f, FontWeight.Medium),      // judul kartu, nama
    titleSmall = style(14f, 19f, FontWeight.Medium),       // judul kecil, harga
    bodyLarge = style(15f, 21f, FontWeight.Normal),        // isi utama, kolom isian
    bodyMedium = style(14f, 20f, FontWeight.Normal),       // isi
    bodySmall = style(12f, 16f, FontWeight.Normal),        // keterangan
    labelLarge = style(14f, 18f, FontWeight.Medium),       // teks tombol
    labelMedium = style(12f, 16f, FontWeight.Medium),      // chip, label kecil
    labelSmall = style(11f, 13f, FontWeight.Normal),       // caption
)
