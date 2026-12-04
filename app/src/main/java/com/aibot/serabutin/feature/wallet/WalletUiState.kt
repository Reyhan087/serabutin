package com.aibot.serabutin.feature.wallet

import com.aibot.serabutin.domain.model.Transaction
import com.aibot.serabutin.domain.model.Wallet

data class WalletUiState(
    val wallet: Wallet? = null,              // null = masih memuat
    val transactions: List<Transaction> = emptyList(),
    val showTopUp: Boolean = false,
    val topUpInput: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,             // pesan sukses singkat
)
