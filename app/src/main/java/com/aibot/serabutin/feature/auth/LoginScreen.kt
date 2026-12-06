package com.aibot.serabutin.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.R

/**
 * S-03 Masuk / Daftar (satu layar, berganti mode). Latar putih, logo di atas, dua kolom isian,
 * "Tampilkan password" + "Lupa password?", tombol kapsul, lalu gelombang biru di bawah berisi
 * teks persetujuan dan tautan pindah mode. Tidak ada kode Firebase di composable.
 */
@Composable
fun LoginScreen(
    onLoggedIn: (needsProfile: Boolean) -> Unit,
    viewModel: LoginViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.needsProfile) { state.needsProfile?.let(onLoggedIn) }
    val register = state.isRegisterMode

    Box(Modifier.fillMaxSize().background(Color.White)) {
        // ---------- gelombang (latar) ----------
        AuthWaves(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(250.dp))

        // ---------- isi ----------
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
                .padding(bottom = 200.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.width(64.dp))
            Spacer(Modifier.height(10.dp))
            Image(painterResource(R.drawable.logo_wordmark), contentDescription = "Serabut.in", modifier = Modifier.width(118.dp))
            Spacer(Modifier.height(40.dp))

            Text(
                if (register) "Daftar dengan email" else "Masuk dengan email",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            AuthField(state.email, viewModel::onEmailChange, "Email", KeyboardType.Email)
            Spacer(Modifier.height(12.dp))
            AuthField(
                state.password, viewModel::onPasswordChange, "Password", KeyboardType.Password,
                hidden = !state.showPassword,
            )

            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = viewModel::toggleShowPassword),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = state.showPassword, onCheckedChange = { viewModel.toggleShowPassword() }, modifier = Modifier.size(40.dp))
                    Text("Tampilkan password", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (!register) {
                    TextButton(onClick = viewModel::forgotPassword, enabled = !state.isLoading) {
                        Text("Lupa password?", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
            state.info?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = viewModel::submit,
                enabled = !state.isLoading,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(50.dp),
            ) {
                if (state.isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                else Text(if (register) "DAFTAR" else "MASUK", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }

            if (viewModel.showDemoButtons) {
                Spacer(Modifier.height(16.dp))
                Text("Demo (khusus debug)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DEMO_ACCOUNTS.forEach { acc ->
                        TextButton(onClick = { viewModel.loginDemo(acc) }, enabled = !state.isLoading) { Text(acc.label) }
                    }
                }
            }
        }

        // ---------- kaki halaman (digambar paling atas supaya tautan Daftar/Masuk bisa diketuk) ----------
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 32.dp, end = 32.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                buildAnnotatedString {
                    append(if (register) "Dengan mendaftar, kamu setuju dengan\n" else "Dengan masuk, kamu setuju dengan\n")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Kebijakan Privasi & Syarat Layanan") }
                },
                // Kecil supaya muat di area biru tua tanpa menempel ke garis gelombang.
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Text(
                buildAnnotatedString {
                    append(if (register) "Sudah punya akun? " else "Belum punya akun? ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(if (register) "Masuk" else "Daftar") }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = viewModel::toggleMode).padding(8.dp),
            )
        }
    }
}

@Composable
private fun AuthField(value: String, onChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType, hidden: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedContainerColor = Color.White,
            focusedContainerColor = Color.White,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
