package com.aibot.serabutin.feature.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.data.repository.WalletRepository
import com.aibot.serabutin.di.AppContainer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WalletViewModel : ViewModel() {
    private val repo = AppContainer.walletRepository
    private val uid = AppContainer.authRepository.currentUid

    private val _state = MutableStateFlow(WalletUiState())
    val state: StateFlow<WalletUiState> = _state

    init {
        if (uid != null) {
            viewModelScope.launch {
                repo.observeWallet(uid)
                    .catch { e -> _state.update { it.copy(error = "Gagal memuat saldo: ${e.message}") } }
                    .collect { w -> _state.update { it.copy(wallet = w) } }
            }
            viewModelScope.launch {
                repo.observeMyWithdrawals(uid)
                    .catch { }
                    .collect { list -> _state.update { it.copy(withdrawals = list) } }
            }
            viewModelScope.launch {
                repo.observeTransactions(uid)
                    .catch { e -> _state.update { it.copy(error = "Gagal memuat riwayat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(transactions = list) } }
            }
        }
    }

    // ---------- tarik saldo ----------
    fun openWithdraw() = _state.update {
        it.copy(showWithdraw = true, wdAmount = "", wdMethod = "", wdAccountNumber = "", wdAccountName = "", error = null)
    }
    fun closeWithdraw() = _state.update { it.copy(showWithdraw = false) }
    fun onWdAmount(v: String) = _state.update { it.copy(wdAmount = v.filter(Char::isDigit).take(8), error = null) }
    fun onWdMethod(v: String) = _state.update { it.copy(wdMethod = v, error = null) }
    fun onWdAccountNumber(v: String) = _state.update { it.copy(wdAccountNumber = v.filter(Char::isDigit).take(20), error = null) }
    fun onWdAccountName(v: String) = _state.update { it.copy(wdAccountName = v.take(60), error = null) }

    fun submitWithdraw() {
        val s = _state.value
        val amount = s.wdAmount.toLongOrNull() ?: 0L
        val available = s.wallet?.available ?: 0L
        val error = when {
            amount < WalletRepository.MIN_WITHDRAW -> "Minimal tarik ${formatRupiah(WalletRepository.MIN_WITHDRAW)}"
            amount > available -> "Saldo tersedia hanya ${formatRupiah(available)}"
            s.wdMethod.isBlank() -> "Pilih bank atau e-wallet tujuan"
            s.wdAccountNumber.length < 8 -> "Nomor rekening / HP tujuan belum benar"
            s.wdAccountName.trim().length < 3 -> "Isi nama pemilik rekening"
            else -> null
        }
        if (error != null) { _state.update { it.copy(error = error) }; return }
        val u = uid ?: return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val name = runCatching { AppContainer.userRepository.getUser(u)?.displayName }.getOrNull().orEmpty()
            runCatching { repo.requestWithdraw(u, name, amount, s.wdMethod, s.wdAccountNumber, s.wdAccountName.trim()) }
                .onSuccess {
                    _state.update {
                        it.copy(isSubmitting = false, showWithdraw = false, message = "Penarikan ${formatRupiah(amount)} diajukan, menunggu diproses Admin")
                    }
                }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal: ${e.message}") } }
        }
    }

    fun openTopUp() = _state.update { it.copy(showTopUp = true, topUpInput = "", error = null) }
    fun closeTopUp() = _state.update { it.copy(showTopUp = false) }
    fun dismissMessage() = _state.update { it.copy(message = null) }

    /** Hanya angka yang disimpan, misalnya "100.000" menjadi "100000". */
    fun onTopUpInput(text: String) = _state.update { it.copy(topUpInput = text.filter(Char::isDigit).take(7)) }

    fun pickPreset(amount: Long) = _state.update { it.copy(topUpInput = amount.toString()) }

    fun submitTopUp() {
        val amount = _state.value.topUpInput.toLongOrNull() ?: 0L
        val error = when {
            amount < MIN_TOPUP -> "Minimal top-up ${formatRupiah(MIN_TOPUP)}"
            amount > WalletRepository.MAX_TOPUP -> "Maksimal top-up ${formatRupiah(WalletRepository.MAX_TOPUP)} sekali transaksi"
            else -> null
        }
        if (error != null) { _state.update { it.copy(error = error) }; return }
        val u = uid ?: return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { repo.topUp(u, amount) }
                .onSuccess {
                    _state.update {
                        it.copy(isSubmitting = false, showTopUp = false, message = "Top-up ${formatRupiah(amount)} berhasil")
                    }
                }
                .onFailure { e ->
                    val msg = if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                        "Ditolak server. Pastikan Security Rules dompet sudah diperbarui."
                    else "Top-up gagal: ${e.message}"
                    _state.update { it.copy(isSubmitting = false, error = msg) }
                }
        }
    }

    companion object {
        const val MIN_TOPUP = 10_000L
        val PRESETS = listOf(50_000L, 100_000L, 250_000L, 500_000L, 1_000_000L)
        val WITHDRAW_METHODS = listOf("BCA", "BRI", "BNI", "Mandiri", "GoPay", "OVO", "DANA")
    }
}
