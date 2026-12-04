package com.aibot.serabutin.core.util

import java.text.NumberFormat
import java.util.Locale

/** 150000 -> "Rp150.000" */
fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return "Rp" + nf.format(amount)
}

private val DATE_TIME = java.text.SimpleDateFormat("EEE, d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

/** Epoch millis -> "Sab, 6 Des 2026, 21:51" */
fun formatDateTime(millis: Long): String = DATE_TIME.format(java.util.Date(millis))

/** 90 -> "1 jam 30 menit" */
fun formatDuration(min: Int): String = when {
    min < 60 -> "$min menit"
    min % 60 == 0 -> "${min / 60} jam"
    else -> "${min / 60} jam ${min % 60} menit"
}
