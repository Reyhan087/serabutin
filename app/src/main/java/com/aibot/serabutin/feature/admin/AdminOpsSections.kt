package com.aibot.serabutin.feature.admin

import androidx.activity.compose.BackHandler
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.data.repository.SplitResult
import com.aibot.serabutin.domain.model.TaskType

private val EVENT_LABEL = mapOf("CHECKIN" to "Check-in", "EMERGENCY_TAP" to "Tombol darurat", "PROOF_SENT" to "Bukti dikirim")

@Composable
fun DisputesSection(viewModel: AdminDisputesViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.selected != null) { viewModel.close() }
    val selected = state.selected

    if (selected == null) {
        LazyColumn(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            val list = state.open
            when {
                list == null -> item { CircularProgressIndicator() }
                list.isEmpty() -> item { Text("Tidak ada sengketa yang menunggu.") }
                else -> items(list, key = { it.id }) { d ->
                    Card(onClick = { viewModel.open(d) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(d.taskTitle, style = MaterialTheme.typography.titleMedium)
                            Text("Diajukan ${d.openedByName} · ${formatDateTime(d.createdAt)}", style = MaterialTheme.typography.bodySmall)
                            Text("\"${d.reason}\"", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        }
                    }
                }
            }
        }
        return
    }

    val task = state.task
    LazyColumn(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { BackButton(onClick = viewModel::close, label = "Antrian sengketa", enabled = !state.isSubmitting) }
        item { Text(selected.taskTitle, style = MaterialTheme.typography.headlineSmall) }
        item { Text("Alasan dari ${selected.openedByName}: \"${selected.reason}\"", style = MaterialTheme.typography.bodyMedium) }
        if (task == null) {
            item { CircularProgressIndicator() }
        } else {
            item {
                Text(
                    "Bayaran ${formatRupiah(task.pay)} · biaya layanan ${task.feePercent}% · revisi ${task.revisionCount}x",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            task.revisionNote?.let { item { Text("Catatan revisi terakhir: $it", style = MaterialTheme.typography.bodySmall) } }
            item { HorizontalDivider() }
            item { Text("Bukti kerja", style = MaterialTheme.typography.titleSmall) }
            if (state.proofs.isEmpty()) item { Text("Tidak ada bukti.", style = MaterialTheme.typography.bodySmall) }
            items(state.proofs, key = { "p" + it.round }) { p ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Kiriman ke-${p.round} · ${formatDateTime(p.submittedAt)}", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(p.photoUrls) { url -> RemoteImage(url, Modifier.size(120.dp)) }
                    }
                    Text(p.note, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (task.type == TaskType.ONSITE) {
                item { Text("Log Mode Aman", style = MaterialTheme.typography.titleSmall) }
                val events = state.safeSession?.events.orEmpty()
                if (events.isEmpty()) item { Text("Tidak ada catatan (penggarap belum check-in).", style = MaterialTheme.typography.bodySmall) }
                items(events.size) { i ->
                    val e = events[i]
                    Text("• ${EVENT_LABEL[e.type] ?: e.type} · ${formatDateTime(e.at)}", style = MaterialTheme.typography.bodySmall)
                }
            }
            item { HorizontalDivider() }
            item { Text("Keputusan: bagian penggarap", style = MaterialTheme.typography.titleSmall) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 25, 50, 75, 100).forEach { p ->
                        FilterChip(selected = state.workerPct == p, onClick = { viewModel.onPct(p) }, label = { Text("$p%") })
                    }
                }
            }
            item {
                val split = SplitResult.of(task.pay, task.feePercent, state.workerPct)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Penggarap terima ${formatRupiah(split.workerNet)} (setelah biaya ${formatRupiah(split.fee)})")
                        Text("Pemberi tugas dapat kembali ${formatRupiah(split.posterBack)}")
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = state.note, onValueChange = viewModel::onNote,
                    label = { Text("Alasan keputusan (dibaca kedua pihak)") },
                    minLines = 2, modifier = Modifier.fillMaxWidth(),
                )
            }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item {
                Button(onClick = viewModel::resolve, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.isSubmitting) "Memproses..." else "Putuskan sengketa")
                }
            }
        }
    }
}

@Composable
fun WithdrawalsSection(viewModel: AdminWithdrawalsViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                "Simulasi: transfer dilakukan manual di luar aplikasi, lalu tandai selesai di sini.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        val list = state.pending
        when {
            list == null -> item { CircularProgressIndicator() }
            list.isEmpty() -> item { Text("Tidak ada penarikan yang menunggu.") }
            else -> items(list, key = { it.id }) { w ->
                val busy = state.busyId == w.id
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(w.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(formatRupiah(w.amount), fontWeight = FontWeight.SemiBold)
                        }
                        Text("${w.method} · ${w.accountNumber} a.n. ${w.accountName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Diajukan ${formatDateTime(w.createdAt)}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Button(onClick = { viewModel.markDone(w) }, enabled = !busy) { Text("Tandai selesai") }
                            OutlinedButton(onClick = { viewModel.reject(w) }, enabled = !busy) { Text("Tolak") }
                        }
                    }
                }
            }
        }
    }
}
