package com.aibot.serabutin.feature.posttask

import com.aibot.serabutin.domain.model.GeoPoint
import com.aibot.serabutin.domain.model.TaskType

/** Langkah formulir: 0 Info dasar, 1 Jenis & lokasi, 2 Bayaran & waktu, 3 Ringkasan. */
data class PostTaskUiState(
    val step: Int = 0,
    // Langkah 1
    val title: String = "",
    val description: String = "",
    val category: String = "",
    // Langkah 2
    val type: TaskType = TaskType.ONLINE,
    val address: String = "",
    val location: GeoPoint? = null,
    val isLocating: Boolean = false,
    // Langkah 3
    val payInput: String = "",
    val startAt: Long? = null,       // epoch millis
    val durationMin: Int = 60,
    // Data pendukung
    val myLevel: Int = 1,
    val available: Long? = null,     // saldo tersedia
    val feePercent: Int = 5,
    // Dari "Pesan jasa"
    val serviceTitle: String? = null,
    val serviceOwnerName: String? = null,
    // Status kirim
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val posted: Boolean = false,
    val savedAsDraft: Boolean = false,
) {
    val pay: Long get() = payInput.toLongOrNull() ?: 0L
}
