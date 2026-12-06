package com.aibot.serabutin.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.BuildConfig
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Akun demo untuk tombol "Masuk sebagai demo" (hanya di build debug). */
data class DemoAccount(val label: String, val email: String, val password: String = "demo1234")

val DEMO_ACCOUNTS = listOf(
    DemoAccount("Raka", "raka@demo.serabut.in"),
    DemoAccount("Sari", "sari@demo.serabut.in"),
    DemoAccount("Admin", "admin@demo.serabut.in"),
)

/**
 * Pola MVVM yang ditiru semua fitur:
 * Screen membaca uiState dan memanggil fungsi di sini; ViewModel memanggil repository.
 */
class LoginViewModel : ViewModel() {
    private val auth = AppContainer.authRepository
    private val users = AppContainer.userRepository

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    val showDemoButtons: Boolean = BuildConfig.DEBUG

    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, error = null, info = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, error = null) }
    fun toggleMode() = _uiState.update { it.copy(isRegisterMode = !it.isRegisterMode, error = null, info = null) }
    fun toggleShowPassword() = _uiState.update { it.copy(showPassword = !it.showPassword) }

    /** "Lupa?": kirim email atur ulang password ke email yang sudah diketik. */
    fun forgotPassword() {
        val email = _uiState.value.email.trim()
        if (!email.contains("@")) {
            _uiState.update { it.copy(error = "Ketik email akunmu dulu, lalu ketuk Lupa password.", info = null) }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null, info = null) }
        viewModelScope.launch {
            auth.sendPasswordReset(email)
                .onSuccess { _uiState.update { it.copy(isLoading = false, info = "Tautan atur ulang password dikirim ke $email.") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) } }
        }
    }

    fun submit() {
        val s = _uiState.value
        if (!s.email.contains("@")) { _uiState.update { it.copy(error = "Email tidak valid") }; return }
        if (s.password.length < 6) { _uiState.update { it.copy(error = "Password minimal 6 karakter") }; return }
        authenticate(s.email, s.password, register = s.isRegisterMode)
    }

    fun loginDemo(account: DemoAccount) {
        _uiState.update { it.copy(email = account.email, password = account.password, isRegisterMode = false) }
        authenticate(account.email, account.password, register = false)
    }

    private fun authenticate(email: String, password: String, register: Boolean) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = if (register) auth.signUp(email, password) else auth.signIn(email, password)
            result
                .onSuccess { uid ->
                    // Akun baru, atau akun lama yang belum isi profil, diarahkan ke Lengkapi Profil.
                    val profile = runCatching { users.getUser(uid) }.getOrNull()
                    _uiState.update { it.copy(isLoading = false, needsProfile = profile == null) }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) } }
        }
    }
}
