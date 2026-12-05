package com.aibot.serabutin.core.config

/** Isi dokumen Firestore config/app. Nilai default = yang disetujui 3 Des. */
data class AppConfig(
    val checkInRadiusM: Int = 200,
    val maxRevisions: Int = 2,
    val autoApproveHours: Int = 72,
    val l3MinTasks: Int = 5,
    val l3MinRating: Double = 4.5,
    val faceToFaceMinLevel: Int = 2,
    val maxProofPhotos: Int = 5,
    val serviceFeePercent: Int = 5,
    val categories: List<String> = listOf(
        "Antriin", "Creative", "Desain Grafis", "Digital", "Fisik", "Fotografi",
        "Nemenin", "Programming", "Random", "Titip Beli", "Video Editing",
    ),
)
