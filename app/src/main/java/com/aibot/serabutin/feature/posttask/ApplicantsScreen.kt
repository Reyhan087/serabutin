package com.aibot.serabutin.feature.posttask

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.filled.Star
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.Amber40
import com.aibot.serabutin.ui.theme.StatusDone
import androidx.compose.foundation.layout.Arrangement
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.ApplicationStatus
import com.aibot.serabutin.domain.model.TaskApplication
import com.aibot.serabutin.domain.model.TaskStatus

@Composable
fun ApplicantsScreen(onBack: () -> Unit, viewModel: ApplicantsViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val task = state.task
    val canChoose = task?.status == TaskStatus.OPEN

    LazyColumn(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BackButton(onClick = onBack) }
        item { Text("Pelamar", style = MaterialTheme.typography.headlineSmall) }
        if (task != null) item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${task.title} · ${formatRupiah(task.pay)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                StatusChip(task.status)
            }
        }
        if (task != null && !canChoose) item {
            Text(
                "Penggarap sudah dipilih. Pantau pengerjaannya di tab Aktivitas.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        val list = state.applicants
        when {
            list == null -> item { CircularProgressIndicator() }
            list.isEmpty() -> item { Text("Belum ada pelamar. Tugas Terbuka tampil di Beranda pengguna lain.") }
            else -> items(list, key = { it.workerId }) { app ->
                ApplicantCard(app, canChoose = canChoose, onChoose = { viewModel.askChoose(app) })
            }
        }
    }

    state.confirm?.let { app ->
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) viewModel.dismissConfirm() },
            title = { Text("Pilih ${app.workerName}?") },
            text = {
                Text(
                    "Tugas akan berstatus Dikerjakan dan tidak bisa dibatalkan lagi. " +
                        "Dana tetap ditahan sampai kamu menyetujui hasil kerjanya."
                )
            },
            confirmButton = {
                Button(onClick = viewModel::choose, enabled = !state.isSubmitting) {
                    Text(if (state.isSubmitting) "Memproses..." else "Pilih")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissConfirm, enabled = !state.isSubmitting) { Text("Batal") } },
        )
    }
}

@Composable
private fun ApplicantCard(app: TaskApplication, canChoose: Boolean, onChoose: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(app.workerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                LevelBadge(app.workerLevel)
            }
            val rating = if (app.workerRating > 0) "%.1f".format(app.workerRating) else "Belum ada rating"
            IconText(
                Icons.Filled.Star,
                "$rating · ${app.workerTasksCompleted} tugas selesai",
                style = MaterialTheme.typography.bodySmall,
                iconTint = Amber40,
                iconSize = 14,
            )
            Text("\"${app.note}\"", style = MaterialTheme.typography.bodyMedium)
            when {
                app.status == ApplicationStatus.ACCEPTED -> IconText(Icons.Outlined.CheckCircle, "Terpilih", color = StatusDone, iconTint = StatusDone, fontWeight = FontWeight.SemiBold)
                canChoose -> Button(onClick = onChoose, modifier = Modifier.padding(top = 4.dp)) { Text("Pilih jadi penggarap") }
            }
        }
    }
}
