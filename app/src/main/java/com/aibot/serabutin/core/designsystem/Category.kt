package com.aibot.serabutin.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Ikon garis dan warna tiap kategori. */
data class CategoryStyle(val icon: ImageVector, val tint: Color)

private val STYLES = mapOf(
    "Pendidikan" to CategoryStyle(Icons.Outlined.School, Color(0xFF2563EB)),
    "UMKM" to CategoryStyle(Icons.Outlined.Storefront, Color(0xFFD97706)),
    "Lingkungan" to CategoryStyle(Icons.Outlined.Eco, Color(0xFF16A34A)),
    "Transportasi" to CategoryStyle(Icons.Outlined.TwoWheeler, Color(0xFFDC2626)),
    "Kesehatan non-medis" to CategoryStyle(Icons.Outlined.FavoriteBorder, Color(0xFF0D9488)),
    "Desain & Kreatif" to CategoryStyle(Icons.Outlined.Palette, Color(0xFF9333EA)),
    "Teknologi & Web" to CategoryStyle(Icons.Outlined.Computer, Color(0xFF0284C7)),
    "Lainnya" to CategoryStyle(Icons.Outlined.GridView, Color(0xFF475569)),
)

fun categoryStyle(category: String): CategoryStyle = STYLES[category] ?: CategoryStyle(Icons.Outlined.Category, Color(0xFF64748B))

/** Nama pendek untuk grid kategori. */
fun categoryShortName(category: String): String = when (category) {
    "Kesehatan non-medis" -> "Kesehatan"
    "Desain & Kreatif" -> "Kreatif"
    "Teknologi & Web" -> "Teknologi"
    else -> category
}
