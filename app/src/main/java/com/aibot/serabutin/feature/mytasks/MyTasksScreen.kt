package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyTasksScreen(
    onPostTask: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    viewModel: MyTasksViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    var confirmCancel by remember { mutableStateOf<Task?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tugas Saya", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Button(onClick = onPostTask) { Text("+ Pasang") }
            }
        }
        item { Text("Yang saya pasang", style = MaterialTheme.typography.titleMedium) }

        (state.message ?: state.error)?.let { msg ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        msg,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::dismissMessage) { Text("OK") }
                }
            }
        }

        val posted = state.posted
        when {
            posted == null -> item { CircularProgressIndicator() }
            posted.isEmpty() -> item {
                Text("Belum ada tugas. Tekan \"+ Pasang\" untuk membuat tugas pertamamu.", style = MaterialTheme.typography.bodyMedium)
            }
            else -> items(posted, key = { it.id }) { task ->
                PostedTaskCard(
                    task = task,
                    busy = state.busyTaskId == task.id,
                    onPublish = { viewModel.publish(task.id) },
                    onCancel = { confirmCancel = task },
                    onDelete = { viewModel.deleteDraft(task.id) },
                    onApplicants = { onOpenApplicants(task.id) },
                    onProgress = { onOpenProgress(task.id) },
                )
            }
        }
        item { Text("Yang saya kerjakan", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
        if (state.working.isEmpty()) {
            item { Text("Belum ada. Lamar tugas di Beranda, tugas yang kamu menangkan muncul di sini.", style = MaterialTheme.typography.bodySmall) }
        } else {
            items(state.working, key = { "w-" + it.id }) { task ->
                TaskCard(task, onClick = { onOpenProgress(task.id) }, showStatus = true)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    confirmCancel?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmCancel = null },
            title = { Text("Batalkan tugas?") },
            text = { Text("\"${task.title}\" akan ditutup dan ${formatRupiah(task.pay)} kembali ke saldo tersedia.") },
            confirmButton = {
                Button(onClick = { viewModel.cancel(task.id); confirmCancel = null }) { Text("Batalkan tugas") }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = null }) { Text("Tidak") } },
        )
    }
}

@Composable
private fun PostedTaskCard(
    task: Task,
    busy: Boolean,
    onPublish: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onApplicants: () -> Unit,
    onProgress: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                StatusChip(task.status)
            }
            Text(
                "${task.category} · ${if (task.type == TaskType.ONLINE) "Online" else "Tatap muka"}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Mulai ${DATE_FORMAT.format(Date(task.startAt))}", style = MaterialTheme.typography.bodySmall)
            Text(formatRupiah(task.pay), style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                when (task.status) {
                    TaskStatus.DRAFT -> {
                        Button(onClick = onPublish, enabled = !busy) { Text("Terbitkan") }
                        OutlinedButton(onClick = onDelete, enabled = !busy) { Text("Hapus") }
                    }
                    TaskStatus.OPEN -> {
                        Button(onClick = onApplicants, enabled = !busy) { Text("Lihat pelamar") }
                        OutlinedButton(onClick = onCancel, enabled = !busy) { Text("Batalkan") }
                    }
                    TaskStatus.CANCELLED -> Unit
                    TaskStatus.SUBMITTED -> Button(onClick = onProgress) { Text("Tinjau hasil") }
                    else -> OutlinedButton(onClick = onProgress) { Text("Lihat progres") }
                }
                if (busy) CircularProgressIndicator(Modifier.padding(start = 8.dp))
            }
        }
    }
}

private val DATE_FORMAT = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
