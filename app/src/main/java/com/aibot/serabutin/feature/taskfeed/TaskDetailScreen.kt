package com.aibot.serabutin.feature.taskfeed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Celebration
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress
import androidx.compose.foundation.layout.Arrangement
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.core.util.formatDuration
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.ApplicationStatus
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.FeeCalculator

@Composable
fun TaskDetailScreen(
    onBack: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    viewModel: TaskDetailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBack)
        }
        val task = state.task
        if (state.loading) CircularProgressIndicator()
        else if (task == null) Text("Tugas tidak ditemukan atau sudah tidak terbuka.")
        else TaskDetailBody(state, task, viewModel, onOpenApplicants, onOpenProgress)
    }

    if (state.showApplyDialog) ApplyDialog(state, viewModel)
}

@Composable
private fun ColumnScope.TaskDetailBody(
    state: TaskDetailUiState,
    task: Task,
    viewModel: TaskDetailViewModel,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(task.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                StatusChip(task.status)
            }
            Text(
                "${task.category} · ${if (task.type == TaskType.ONLINE) "Online" else "Tatap muka"}",
                style = MaterialTheme.typography.labelLarge,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dipasang oleh ${task.posterName}", style = MaterialTheme.typography.bodyMedium)
                LevelBadge(task.posterLevel)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatRupiah(task.pay), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Kamu terima ${formatRupiah(FeeCalculator.netForWorker(task.pay, task.feePercent))} " +
                            "setelah biaya layanan ${task.feePercent}%.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    IconText(Icons.Outlined.Shield, "Dana sudah ditahan di Serabut.in (escrow)", style = MaterialTheme.typography.bodySmall, iconTint = StatusDone, iconSize = 16)
                }
            }

            Text("Deskripsi", style = MaterialTheme.typography.titleSmall)
            Text(task.description, style = MaterialTheme.typography.bodyMedium)
            if (task.photoUrls.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    items(task.photoUrls.size) { i ->
                        com.aibot.serabutin.core.designsystem.RemoteImage(
                            task.photoUrls[i],
                            Modifier.size(140.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)),
                        )
                    }
                }
            }
            HorizontalDivider()
            IconText(Icons.Outlined.CalendarMonth, "Mulai ${formatDateTime(task.startAt)}")
            IconText(Icons.Outlined.Timer, "Perkiraan ${formatDuration(task.durationMin)}", iconTint = StatusProgress)
            if (task.type == TaskType.ONSITE) {
                IconText(Icons.Outlined.Place, task.address.orEmpty(), iconTint = StatusProblem, maxLines = 2)
                Text(
                    "Tugas tatap muka memakai Mode Aman: check-in di lokasi, timer, dan tombol kontak darurat.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (!state.showApplyDialog) state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }

        // Tombol bawah tergantung siapa yang membuka
        val app = state.myApplication
        when {
            state.isMine && task.status == TaskStatus.OPEN -> Button(onClick = { onOpenApplicants(task.id) }, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat pelamar")
            }
            state.isMine || (state.me != null && task.workerId == state.me.uid) -> Button(onClick = { onOpenProgress(task.id) }, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat progres tugas")
            }
            app?.status == ApplicationStatus.ACCEPTED -> Button(onClick = { onOpenProgress(task.id) }, modifier = Modifier.fillMaxWidth()) {
                IconLabel(Icons.Outlined.Celebration, "Kamu terpilih! Buka pengerjaan")
            }
            app != null -> Text(
                when (app.status) {
                    ApplicationStatus.PENDING -> "Lamaran terkirim. Tunggu pemberi tugas memilih."
                    ApplicationStatus.ACCEPTED -> "Kamu terpilih! Lihat di tab Aktivitas."
                    ApplicationStatus.WITHDRAWN -> "Lamaran ditarik."
                },
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            task.status == TaskStatus.OPEN -> Button(onClick = viewModel::openApply, modifier = Modifier.fillMaxWidth()) {
                Text("Lamar tugas ini")
            }
        }
}

@Composable
private fun ApplyDialog(state: TaskDetailUiState, viewModel: TaskDetailViewModel) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) viewModel.closeApply() },
            title = { Text("Lamar tugas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ceritakan singkat kenapa kamu cocok. Pesan ini dibaca pemberi tugas.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = state.note, onValueChange = viewModel::onNote,
                        label = { Text("Pesan") },
                        placeholder = { Text("Contoh: Sudah 2 tahun pakai Canva, bisa selesai besok sore") },
                        minLines = 3, modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::submitApply, enabled = !state.isSubmitting) {
                    Text(if (state.isSubmitting) "Mengirim..." else "Kirim lamaran")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::closeApply, enabled = !state.isSubmitting) { Text("Batal") } },
        )
}
