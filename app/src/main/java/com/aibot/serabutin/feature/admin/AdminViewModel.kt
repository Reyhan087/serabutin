package com.aibot.serabutin.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Verification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val pending: List<Verification>? = null,     // null = memuat
    val selected: Verification? = null,          // sedang dibuka
    val ktp: String? = null,                     // Base64
    val selfie: String? = null,
    val loadingImages: Boolean = false,
    val rejectReason: String = "",
    val showReject: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

/** S-21 Beranda Admin + S-22 Antrian Verifikasi. */
class AdminViewModel : ViewModel() {
    private val repo = AppContainer.verificationRepository
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state

    init {
        viewModelScope.launch {
            repo.observePending()
                .catch { e -> _state.update { it.copy(pending = emptyList(), error = "Gagal memuat antrian: ${e.message}") } }
                .collect { list -> _state.update { it.copy(pending = list) } }
        }
    }

    fun open(v: Verification) {
        _state.update { it.copy(selected = v, ktp = null, selfie = null, loadingImages = true, error = null, message = null) }
        viewModelScope.launch {
            runCatching { repo.getImages(v.uid) }
                .onSuccess { (k, s) -> _state.update { it.copy(ktp = k, selfie = s, loadingImages = false) } }
                .onFailure { e -> _state.update { it.copy(loadingImages = false, error = "Gagal memuat foto: ${e.message}") } }
        }
    }

    fun close() = _state.update { it.copy(selected = null, showReject = false) }
    fun askReject() = _state.update { it.copy(showReject = true, rejectReason = "") }
    fun cancelReject() = _state.update { it.copy(showReject = false) }
    fun onReason(v: String) = _state.update { it.copy(rejectReason = v.take(200), error = null) }

    fun approve() = decide {
        repo.approve(it.uid)
        notify(it.uid, "Akun terverifikasi", "Selamat, akunmu sekarang Level 2 dan bisa mengambil tugas tatap muka.")
        "${it.displayName} disetujui, sekarang Level 2"
    }

    fun reject() {
        val reason = _state.value.rejectReason.trim()
        if (reason.length < 5) { _state.update { it.copy(error = "Tulis alasan penolakan") }; return }
        decide {
            repo.reject(it.uid, reason)
            notify(it.uid, "Verifikasi ditolak", "Alasan: $reason. Silakan ajukan ulang di Profil.")
            "${it.displayName} ditolak"
        }
    }

    private suspend fun notify(to: String, title: String, body: String) =
        AppContainer.notificationRepository.send(to, AppContainer.authRepository.currentUid, title, body)

    private fun decide(action: suspend (Verification) -> String) {
        val v = _state.value.selected ?: return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { action(v) }
                .onSuccess { msg -> _state.update { it.copy(isSubmitting = false, selected = null, showReject = false, message = msg) } }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal: ${e.message}") } }
        }
    }
}

/** Akun di konsol admin: nama (kalau sudah isi profil), email, dan keluar. */
class AdminAccountViewModel : ViewModel() {
    val email: String = AppContainer.authRepository.currentEmail.orEmpty()
    private val _name = MutableStateFlow<String?>(null)
    val name: StateFlow<String?> = _name

    init {
        val uid = AppContainer.authRepository.currentUid
        if (uid != null) {
            viewModelScope.launch {
                _name.value = runCatching { AppContainer.userRepository.getUser(uid) }.getOrNull()?.displayName
            }
        }
    }

    fun signOut() = AppContainer.authRepository.signOut()
}
