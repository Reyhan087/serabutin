package com.aibot.serabutin.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/** S-03 Masuk / Daftar. Tidak ada kode Firebase di composable. */
@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.uiState.collectAsState()
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (state.isRegisterMode) "Daftar" else "Masuk", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = state.email, onValueChange = viewModel::onEmailChange, label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.password, onValueChange = viewModel::onPasswordChange, label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = viewModel::submit, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.isRegisterMode) "Daftar" else "Masuk")
        }
        TextButton(onClick = viewModel::toggleMode) {
            Text(if (state.isRegisterMode) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar")
        }
    }
}
