package com.aibot.serabutin.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun CompleteProfileScreen(onSaved: () -> Unit, viewModel: CompleteProfileViewModel = viewModel()) {
    val s by viewModel.uiState.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Lengkapi profil", style = MaterialTheme.typography.headlineSmall)
        Text("Satu akun bisa memasang tugas sekaligus mengerjakan tugas.", style = MaterialTheme.typography.bodyMedium)

        Field("Nama lengkap", s.displayName) { v -> viewModel.update { it.copy(displayName = v) } }
        Field("Kota", s.city) { v -> viewModel.update { it.copy(city = v) } }
        Field("Keahlian (pisahkan dengan koma)", s.skills) { v -> viewModel.update { it.copy(skills = v) } }
        Field("Nama usaha (opsional)", s.businessName) { v -> viewModel.update { it.copy(businessName = v) } }
        Field("Nomor HP", s.phone, KeyboardType.Phone) { v -> viewModel.update { it.copy(phone = v) } }

        Text("Kontak darurat", style = MaterialTheme.typography.titleMedium)
        Text("Dihubungi lewat tombol darurat saat Mode Aman.", style = MaterialTheme.typography.bodySmall)
        Field("Nama kontak darurat", s.emergencyName) { v -> viewModel.update { it.copy(emergencyName = v) } }
        Field("Nomor kontak darurat", s.emergencyPhone, KeyboardType.Phone) { v -> viewModel.update { it.copy(emergencyPhone = v) } }

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = viewModel::save, enabled = !s.isSaving, modifier = Modifier.fillMaxWidth()) {
            if (s.isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Simpan")
        }
    }
}

@Composable
private fun Field(label: String, value: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type), modifier = Modifier.fillMaxWidth(),
    )
}
