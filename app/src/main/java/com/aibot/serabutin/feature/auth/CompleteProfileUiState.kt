package com.aibot.serabutin.feature.auth

data class CompleteProfileUiState(
    val displayName: String = "",
    val city: String = "",
    val skills: String = "",          // dipisah koma, misalnya "Desain, Ketik"
    val businessName: String = "",   // opsional
    val phone: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)
