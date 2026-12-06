package com.aibot.serabutin.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.R

/**
 * S-05 Lengkapi profil. Latar putih dengan logo S besar yang pudar di belakang kolom isian,
 * isian bergaris bawah, dan tombol panah bulat di kanan bawah untuk menyimpan.
 * Panah kembali = keluar ke layar Masuk (mis. salah email saat daftar).
 */
@Composable
fun CompleteProfileScreen(onSaved: () -> Unit, onSignedOut: () -> Unit, viewModel: CompleteProfileViewModel = viewModel()) {
    val s by viewModel.uiState.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }
    fun back() { viewModel.signOut(); onSignedOut() }
    BackHandler { back() }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        // Logo pudar di belakang isian
        Image(
            painterResource(R.drawable.logo_mark),
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterStart).offset(x = (-70).dp, y = 60.dp).size(320.dp).alpha(0.07f),
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp),
        ) {
            IconButton(onClick = { back() }, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali ke Masuk", tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.padding(horizontal = 32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kenalan dulu, yuk", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Isi data dirimu di bawah ini. Satu akun bisa memasang tugas sekaligus mengerjakannya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UnderlineField("Nama lengkap", s.displayName, { v -> viewModel.update { it.copy(displayName = v) } }, "Contoh: Sari Wulandari")
                UnderlineField("Kota", s.city, { v -> viewModel.update { it.copy(city = v) } }, "Contoh: Bandung")
                UnderlineField("Nomor HP", s.phone, { v -> viewModel.update { it.copy(phone = v) } }, "08xx xxxx xxxx", keyboard = KeyboardType.Phone)
                UnderlineField(
                    "Keahlian", s.skills, { v -> viewModel.update { it.copy(skills = v) } }, "Contoh: Desain, Ketik, Antar barang",
                    required = false,
                )
                UnderlineField(
                    "Nama usaha", s.businessName, { v -> viewModel.update { it.copy(businessName = v) } }, "Opsional",
                    required = false,
                )

                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("KONTAK DARURAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Dihubungi lewat tombol darurat saat Mode Aman di tugas tatap muka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UnderlineField("Nama kontak darurat", s.emergencyName, { v -> viewModel.update { it.copy(emergencyName = v) } }, "Contoh: Ibu")
                UnderlineField(
                    "Nomor kontak darurat", s.emergencyPhone, { v -> viewModel.update { it.copy(emergencyPhone = v) } }, "08xx xxxx xxxx",
                    keyboard = KeyboardType.Phone,
                )

                s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(8.dp))
            }
        }

        // Tombol simpan: panah bulat di kanan bawah
        Surface(
            onClick = viewModel::save,
            enabled = !s.isSaving,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().imePadding().padding(28.dp).size(60.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (s.isSaving) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = Color.White)
                else Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Simpan dan lanjut", tint = Color.White)
            }
        }
    }
}
