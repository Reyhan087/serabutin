package com.aibot.serabutin.feature.auth

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Contoh pola MVVM yang ditiru semua fitur:
 * Screen membaca uiState dan memanggil fungsi di sini; ViewModel memanggil repository.
 */
class LoginViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, error = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, error = null) }
    fun toggleMode() = _uiState.update { it.copy(isRegisterMode = !it.isRegisterMode, error = null) }

    fun submit() {
        val s = _uiState.value
        if (!s.email.contains("@")) { _uiState.update { it.copy(error = "Email tidak valid") }; return }
        if (s.password.length < 6) { _uiState.update { it.copy(error = "Password minimal 6 karakter") }; return }
        // TODO: panggil AuthRepository (Firebase Auth) di viewModelScope.launch { ... }
    }
}
