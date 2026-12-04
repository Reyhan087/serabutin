package com.aibot.serabutin.feature.verification

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.domain.model.Verification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VerificationUiState(
    val me: User? = null,
    val verification: Verification? = null,
    val loaded: Boolean = false,
    val ktp: Uri? = null,
    val selfie: Uri? = null,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

/** S-20 Verifikasi Akun: unggah KTP + selfie untuk naik ke Level 2. */
class VerificationViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(VerificationUiState())
    val state: StateFlow<VerificationUiState> = _state

    init {
        uid?.let { u ->
            viewModelScope.launch {
                val me = runCatching { AppContainer.userRepository.getUser(u) }.getOrNull()
                _state.update { it.copy(me = me) }
            }
            viewModelScope.launch {
                AppContainer.verificationRepository.observeMine(u).collect { v ->
                    _state.update { it.copy(verification = v, loaded = true) }
                }
            }
        }
    }

    fun onKtp(uri: Uri?) { if (uri != null) _state.update { it.copy(ktp = uri, error = null) } }
    fun onSelfie(uri: Uri?) { if (uri != null) _state.update { it.copy(selfie = uri, error = null) } }

    fun submit() {
        val s = _state.value
        val me = s.me ?: return
        if (s.ktp == null || s.selfie == null) {
            _state.update { it.copy(error = "Pilih foto KTP dan selfie dulu") }
            return
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { AppContainer.verificationRepository.submit(me, s.ktp, s.selfie) }
                .onSuccess { _state.update { it.copy(isSubmitting = false, ktp = null, selfie = null) } }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal mengirim: ${e.message}") } }
        }
    }
}
