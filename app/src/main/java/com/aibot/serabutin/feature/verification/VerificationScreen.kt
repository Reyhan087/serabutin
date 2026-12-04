package com.aibot.serabutin.feature.verification

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Verified
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusProgress
import android.net.Uri
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.UriImage
import com.aibot.serabutin.domain.model.VerificationStatus

@Composable
fun VerificationScreen(onBack: () -> Unit, viewModel: VerificationViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val cfg = AppConfig()
    val pickKtp = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { viewModel.onKtp(it) }
    val pickSelfie = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { viewModel.onSelfie(it) }
    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BackButton(onClick = onBack)
        Text("Verifikasi Akun", style = MaterialTheme.typography.headlineSmall)

        val me = state.me
        val v = state.verification
        if (me == null || !state.loaded) CircularProgressIndicator() else {

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Level sekarang", style = MaterialTheme.typography.bodyLarge)
            LevelBadge(me.level)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("L1: daftar email. Bisa memasang dan mengerjakan tugas online.", style = MaterialTheme.typography.bodySmall)
                Text("L2: KTP + selfie disetujui Admin. Bisa tugas tatap muka.", style = MaterialTheme.typography.bodySmall)
                Text(
                    "L3: otomatis setelah ${cfg.l3MinTasks} tugas selesai dengan rating ≥ ${cfg.l3MinRating}.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        when {
            me.level >= 2 -> IconText(Icons.Outlined.Verified, "Akunmu sudah terverifikasi (Level 2).", style = MaterialTheme.typography.titleSmall, iconTint = StatusDone)
            v?.status == VerificationStatus.PENDING -> IconText(
                Icons.Outlined.HourglassTop,
                "Pengajuanmu sedang ditinjau Admin.",
                style = MaterialTheme.typography.titleSmall,
                iconTint = StatusProgress,
                maxLines = 2,
            )
            else -> {
                if (v != null && v.status == VerificationStatus.REJECTED) {
                    Text(
                        "Pengajuan sebelumnya ditolak: ${v.reason ?: "-"}. Silakan kirim ulang.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    "Foto KTP dan selfie hanya bisa dilihat Admin, disimpan terkompres, dan tidak ditampilkan ke pengguna lain.",
                    style = MaterialTheme.typography.bodySmall,
                )
                PhotoSlot("1. Foto KTP", state.ktp, enabled = !state.isSubmitting) { pickKtp.launch(imageOnly) }
                PhotoSlot("2. Selfie sambil memegang KTP", state.selfie, enabled = !state.isSubmitting) { pickSelfie.launch(imageOnly) }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = viewModel::submit, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.isSubmitting) "Mengirim..." else "Ajukan verifikasi")
                }
            }
        }
        }
    }
}

@Composable
private fun PhotoSlot(label: String, uri: Uri?, enabled: Boolean, onPick: () -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    if (uri != null) UriImage(uri, Modifier.fillMaxWidth().height(180.dp))
    OutlinedButton(onClick = onPick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(if (uri == null) "Pilih foto" else "Ganti foto")
    }
}
