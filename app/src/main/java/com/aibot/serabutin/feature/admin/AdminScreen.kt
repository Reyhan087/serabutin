package com.aibot.serabutin.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Base64Image
import com.aibot.serabutin.core.util.formatDateTime

@Composable
fun AdminScreen(onBack: () -> Unit, viewModel: AdminViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    BackHandler { if (state.selected != null) viewModel.close() else onBack() }

    if (state.selected == null) QueueList(state, viewModel, onBack) else ReviewDetail(state, viewModel)

    if (state.showReject) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) viewModel.cancelReject() },
            title = { Text("Tolak verifikasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.rejectReason, onValueChange = viewModel::onReason,
                        label = { Text("Alasan (dibaca pengguna)") },
                        placeholder = { Text("Contoh: Foto KTP buram, nama tidak terbaca") },
                        minLines = 2, modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { Button(onClick = viewModel::reject, enabled = !state.isSubmitting) { Text("Tolak") } },
            dismissButton = { TextButton(onClick = viewModel::cancelReject) { Text("Batal") } },
        )
    }
}

@Composable
private fun QueueList(state: AdminUiState, vm: AdminViewModel, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Text("← Kembali") } }
        item { Text("Panel Admin", style = MaterialTheme.typography.headlineSmall) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Antrian verifikasi", style = MaterialTheme.typography.labelLarge)
                    Text("${state.pending?.size ?: "…"}", style = MaterialTheme.typography.headlineMedium)
                    Text("Sengketa dan penarikan saldo menyusul.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        val list = state.pending
        when {
            list == null -> item { CircularProgressIndicator() }
            list.isEmpty() -> item { Text("Tidak ada pengajuan yang menunggu.") }
            else -> items(list, key = { it.uid }) { v ->
                Card(onClick = { vm.open(v) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(v.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("${v.city} · diajukan ${formatDateTime(v.submittedAt)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewDetail(state: AdminUiState, vm: AdminViewModel) {
    val v = state.selected ?: return
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        TextButton(onClick = vm::close, enabled = !state.isSubmitting) { Text("← Antrian") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(v.displayName, style = MaterialTheme.typography.headlineSmall)
            Text("${v.city} · diajukan ${formatDateTime(v.submittedAt)}", style = MaterialTheme.typography.bodySmall)
            Text("Cek: nama di KTP sama dengan nama akun, dan wajah di selfie sama dengan foto KTP.", style = MaterialTheme.typography.bodySmall)
            if (state.loadingImages) CircularProgressIndicator()
            else {
                Text("KTP", style = MaterialTheme.typography.titleSmall)
                Base64Image(state.ktp, Modifier.fillMaxWidth().height(220.dp))
                Text("Selfie", style = MaterialTheme.typography.titleSmall)
                Base64Image(state.selfie, Modifier.fillMaxWidth().height(320.dp))
            }
            if (!state.showReject) state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::askReject, enabled = !state.isSubmitting, modifier = Modifier.weight(1f)) { Text("Tolak") }
            Button(onClick = vm::approve, enabled = !state.isSubmitting && !state.loadingImages, modifier = Modifier.weight(1f)) {
                Text(if (state.isSubmitting) "Memproses..." else "Setujui (L2)")
            }
        }
    }
}
