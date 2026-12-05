package com.aibot.serabutin.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Ikon garis dan warna tiap kategori. */
data class CategoryStyle(val icon: ImageVector, val tint: Color)

private val STYLES = mapOf(
    "Antriin" to CategoryStyle(Icons.Outlined.Schedule, Color(0xFFD97706)),
    "Creative" to CategoryStyle(Icons.Outlined.AutoAwesome, Color(0xFF9333EA)),
    "Desain Grafis" to CategoryStyle(Icons.Outlined.Draw, Color(0xFFDB2777)),
    "Digital" to CategoryStyle(Icons.Outlined.Computer, Color(0xFF0284C7)),
    "Fisik" to CategoryStyle(Icons.Outlined.Inventory2, Color(0xFFB45309)),
    "Fotografi" to CategoryStyle(Icons.Outlined.PhotoCamera, Color(0xFF2563EB)),
    "Nemenin" to CategoryStyle(Icons.Outlined.SentimentSatisfied, Color(0xFF0D9488)),
    "Programming" to CategoryStyle(Icons.Outlined.Code, Color(0xFF1557B7)),
    "Random" to CategoryStyle(Icons.Outlined.Shuffle, Color(0xFF475569)),
    "Titip Beli" to CategoryStyle(Icons.Outlined.ShoppingBag, Color(0xFF16A34A)),
    "Video Editing" to CategoryStyle(Icons.Outlined.Movie, Color(0xFFDC2626)),
)

/** Kategori lama (sebelum 5 Des) tetap punya ikon kalau masih ada di data. */
fun categoryStyle(category: String): CategoryStyle = STYLES[category] ?: CategoryStyle(Icons.Outlined.Category, Color(0xFF64748B))

/** Nama pendek untuk grid kategori dan label kecil. */
fun categoryShortName(category: String): String = when (category) {
    "Desain Grafis" -> "Desain"
    "Video Editing" -> "Video"
    "Programming" -> "Coding"
    "Kesehatan non-medis" -> "Kesehatan"
    "Desain & Kreatif" -> "Kreatif"
    "Teknologi & Web" -> "Teknologi"
    else -> category
}
