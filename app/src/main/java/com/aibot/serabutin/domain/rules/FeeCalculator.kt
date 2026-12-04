package com.aibot.serabutin.domain.rules

object FeeCalculator {
    /** Sama dengan rules: floor(pay * feePercent / 100). */
    fun fee(pay: Long, feePercent: Int): Long = pay * feePercent / 100

    /** Yang diterima penggarap saat dana cair. */
    fun netForWorker(pay: Long, feePercent: Int): Long = pay - fee(pay, feePercent)
}
