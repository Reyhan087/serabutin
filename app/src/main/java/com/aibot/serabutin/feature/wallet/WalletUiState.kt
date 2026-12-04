package com.aibot.serabutin.feature.wallet

import com.aibot.serabutin.domain.model.Transaction
import com.aibot.serabutin.domain.model.Wallet
import com.aibot.serabutin.domain.model.Withdrawal

data class WalletUiState(
    val wallet: Wallet? = null,              // null = masih memuat
    val transactions: List<Transaction> = emptyList(),
    val showTopUp: Boolean = false,
    val topUpInput: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,             // pesan sukses singkat
    // Tarik saldo
    val withdrawals: List<Withdrawal> = emptyList(),
    val showWithdraw: Boolean = false,
    val wdAmount: String = "",
    val wdMethod: String = "",
    val wdAccountNumber: String = "",
    val wdAccountName: String = "",
)
