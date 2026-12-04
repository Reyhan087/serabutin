package com.aibot.serabutin.core.designsystem

import androidx.compose.ui.graphics.Color

/** Ikon (emoji) dan warna latar tiap kategori. Ganti emoji dengan gambar kalau nanti ada aset. */
data class CategoryStyle(val icon: String, val tint: Color)

private val STYLES = mapOf(
    "Pendidikan" to CategoryStyle("📚", Color(0xFF3B82F6)),
    "UMKM" to CategoryStyle("🏪", Color(0xFFF59E0B)),
    "Lingkungan" to CategoryStyle("🌱", Color(0xFF22C55E)),
    "Transportasi" to CategoryStyle("🛵", Color(0xFFEF4444)),
    "Kesehatan non-medis" to CategoryStyle("💚", Color(0xFF14B8A6)),
    "Desain & Kreatif" to CategoryStyle("🎨", Color(0xFFA855F7)),
    "Teknologi & Web" to CategoryStyle("💻", Color(0xFF0EA5E9)),
    "Lainnya" to CategoryStyle("✨", Color(0xFF64748B)),
)

fun categoryStyle(category: String): CategoryStyle = STYLES[category] ?: CategoryStyle("📌", Color(0xFF64748B))

/** Nama pendek untuk grid kategori. */
fun categoryShortName(category: String): String = when (category) {
    "Kesehatan non-medis" -> "Kesehatan"
    "Desain & Kreatif" -> "Kreatif"
    "Teknologi & Web" -> "Teknologi"
    else -> category
}
