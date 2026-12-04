package com.aibot.serabutin.feature.auth

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Diisi setelah berhasil: true = perlu Lengkapi Profil, false = langsung ke Beranda. */
    val needsProfile: Boolean? = null,
)
