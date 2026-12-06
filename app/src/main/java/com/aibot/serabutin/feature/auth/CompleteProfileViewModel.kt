package com.aibot.serabutin.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.data.repository.ProfileInput
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** S-05 Lengkapi Profil. */
class CompleteProfileViewModel : ViewModel() {
    private val auth = AppContainer.authRepository
    private val users = AppContainer.userRepository

    private val _uiState = MutableStateFlow(CompleteProfileUiState())
    val uiState: StateFlow<CompleteProfileUiState> = _uiState.asStateFlow()

    fun update(transform: (CompleteProfileUiState) -> CompleteProfileUiState) =
        _uiState.update { transform(it).copy(error = null) }

    /** Kembali ke layar Masuk (mis. salah email saat daftar). */
    fun signOut() = auth.signOut()

    fun save() {
        val s = _uiState.value
        val error = when {
            s.displayName.isBlank() -> "Nama wajib diisi"
            s.city.isBlank() -> "Kota wajib diisi"
            s.phone.length < 9 -> "Nomor HP tidak valid"
            s.emergencyName.isBlank() || s.emergencyPhone.length < 9 -> "Kontak darurat wajib diisi"
            else -> null
        }
        if (error != null) { _uiState.update { it.copy(error = error) }; return }

        val uid = auth.currentUid ?: run { _uiState.update { it.copy(error = "Sesi habis, silakan masuk lagi") }; return }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatching {
                users.createProfile(
                    uid, ProfileInput(
                        displayName = s.displayName.trim(),
                        city = s.city.trim(),
                        skills = s.skills.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        businessName = s.businessName.trim().ifEmpty { null },
                        email = auth.currentEmail.orEmpty(),
                        phone = s.phone.trim(),
                        emergencyName = s.emergencyName.trim(),
                        emergencyPhone = s.emergencyPhone.trim(),
                    )
                )
            }.onSuccess { _uiState.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, error = "Gagal menyimpan: ${e.message}") } }
        }
    }
}
