package com.aibot.serabutin.core.util

import java.text.NumberFormat
import java.util.Locale

/** 150000 -> "Rp150.000" */
fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return "Rp" + nf.format(amount)
}
