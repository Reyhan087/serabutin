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

/** Epoch millis -> "baru saja", "5 menit lalu", "2 jam lalu", "3 hari lalu". */
fun timeAgo(millis: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - millis).coerceAtLeast(0)
    val min = diff / 60_000
    return when {
        min < 1 -> "baru saja"
        min < 60 -> "$min menit lalu"
        min < 60 * 24 -> "${min / 60} jam lalu"
        min < 60 * 24 * 30 -> "${min / (60 * 24)} hari lalu"
        else -> formatDateTime(millis)
    }
}

/** 15000 -> "Rp15rb", 1500000 -> "Rp1,5jt" (untuk kartu yang sempit). */
fun formatRupiahShort(amount: Long): String = when {
    amount >= 1_000_000 -> {
        val jt = amount / 100_000 / 10.0
        "Rp" + (if (jt % 1.0 == 0.0) jt.toLong().toString() else jt.toString().replace('.', ',')) + "jt"
    }
    amount >= 1_000 && amount % 1_000 == 0L -> "Rp${amount / 1_000}rb"
    else -> formatRupiah(amount)
}
