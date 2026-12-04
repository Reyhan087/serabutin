package com.aibot.serabutin.feature.review

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.Amber40
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress
import androidx.compose.foundation.layout.Arrangement
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.Proof
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.aibot.serabutin.domain.rules.TaskStateMachine

@Composable
fun TaskProgressScreen(
    onBack: () -> Unit,
    onSubmitProof: (String) -> Unit,
    onOpenSafeMode: (String) -> Unit,
    viewModel: TaskProgressViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val task = state.task

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        BackButton(onClick = onBack)
        if (task == null) {
            CircularProgressIndicator()
        } else {
            val isPoster = task.posterId == viewModel.myUid
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Header(task, state, isPoster) }
                state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
                if (state.dialog == null) state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

                item { Text("Hasil kerja", style = MaterialTheme.typography.titleMedium) }
                if (state.proofs.isEmpty()) {
                    item { Text("Belum ada hasil yang dikirim.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(state.proofs, key = { it.round }) { ProofCard(it) }
                }
            }
            Actions(task, isPoster, viewModel, onSubmitProof, onOpenSafeMode)
        }
    }

    state.dialog?.let { d -> ConfirmDialog(d, task, state, viewModel) }
}

@Composable
private fun Header(task: Task, state: TaskProgressUiState, isPoster: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(task.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            StatusChip(task.status)
        }
        Text(
            if (isPoster) "Kamu pemberi tugas ini" else "Kamu penggarap tugas ini · pemberi tugas: ${task.posterName}",
            style = MaterialTheme.typography.bodySmall,
        )
        state.worker?.let { w ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Penggarap: ${w.displayName}", style = MaterialTheme.typography.bodyMedium)
                LevelBadge(w.level)
            }
        }
        Text(
            "Bayaran ${formatRupiah(task.pay)} · penggarap terima ${formatRupiah(FeeCalculator.netForWorker(task.pay, task.feePercent))}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Revisi terpakai: ${task.revisionCount}", style = MaterialTheme.typography.bodySmall)
        if (task.type == TaskType.ONSITE) {
            val c = state.safeSession?.checkIn
            IconText(
                Icons.Outlined.Shield,
                if (c != null) "Penggarap sudah check-in di lokasi ${formatDateTime(c.at)}" else "Penggarap belum check-in di lokasi",
                style = MaterialTheme.typography.bodyMedium,
                iconTint = if (c != null) StatusDone else StatusProgress,
                maxLines = 2,
            )
        }
        if (task.status == TaskStatus.REVISION && !task.revisionNote.isNullOrBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Catatan revisi", style = MaterialTheme.typography.titleSmall)
                    Text(task.revisionNote)
                }
            }
        }
    }
}

@Composable
private fun ProofCard(proof: Proof) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Kiriman ke-${proof.round} · ${formatDateTime(proof.submittedAt)}", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(proof.photoUrls) { url -> RemoteImage(url, Modifier.size(160.dp)) }
            }
            Text(proof.note, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Actions(
    task: Task,
    isPoster: Boolean,
    vm: TaskProgressViewModel,
    onSubmitProof: (String) -> Unit,
    onOpenSafeMode: (String) -> Unit,
) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (task.status) {
            TaskStatus.IN_PROGRESS, TaskStatus.REVISION ->
                if (isPoster) Text("Menunggu penggarap mengirim hasil.", style = MaterialTheme.typography.bodyMedium)
                else if (task.type == TaskType.ONSITE) Button(onClick = { onOpenSafeMode(task.id) }, modifier = Modifier.fillMaxWidth()) {
                    IconLabel(Icons.Outlined.Shield, "Buka Mode Aman")
                }
                else Button(onClick = { onSubmitProof(task.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (task.status == TaskStatus.REVISION) "Kirim hasil revisi" else "Kirim hasil kerja")
                }

            TaskStatus.SUBMITTED -> if (isPoster) {
                Button(onClick = { vm.open(ProgressDialog.APPROVE) }, modifier = Modifier.fillMaxWidth(), enabled = !state.isSubmitting) {
                    Text("Setujui & cairkan dana")
                }
                val canRevise = TaskStateMachine.canRequestRevision(task.status, task.revisionCount, vm.config.maxRevisions)
                OutlinedButton(onClick = { vm.open(ProgressDialog.REVISION) }, modifier = Modifier.fillMaxWidth(), enabled = canRevise) {
                    Text(if (canRevise) "Minta revisi" else "Batas revisi habis")
                }
            } else {
                val due = (task.submittedAt ?: 0L) + vm.config.autoApproveHours * 3_600_000L
                val canClaim = TaskStateMachine.canClaimPayment(task.status, task.submittedAt, System.currentTimeMillis(), vm.config.autoApproveHours)
                Text(
                    if (canClaim) "Pemberi tugas belum merespons lebih dari ${vm.config.autoApproveHours} jam. Kamu bisa klaim pembayaran."
                    else "Menunggu ditinjau. Kalau belum direspons, kamu bisa klaim pembayaran mulai ${formatDateTime(due)}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (canClaim) Button(onClick = { vm.open(ProgressDialog.CLAIM) }, modifier = Modifier.fillMaxWidth()) { Text("Klaim pembayaran") }
            }

            TaskStatus.DISPUTED -> IconText(
                Icons.Outlined.Gavel,
                "Sedang disengketakan. Admin akan meninjau bukti, catatan revisi, dan log Mode Aman. Dana tetap ditahan.",
                style = MaterialTheme.typography.bodyMedium,
                iconTint = StatusProblem,
                maxLines = 4,
            )

            TaskStatus.RESOLVED -> {
                val d = state.dispute
                IconText(
                    Icons.Outlined.Gavel,
                    "Diputus Admin: penggarap ${d?.workerPct ?: "-"}%, pemberi tugas ${d?.posterPct ?: "-"}%.",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                )
                d?.decisionNote?.let { Text("Catatan Admin: $it", style = MaterialTheme.typography.bodySmall) }
            }

            TaskStatus.COMPLETED -> {
                IconText(
                    Icons.Outlined.CheckCircle,
                    if (isPoster) "Selesai. Dana sudah diteruskan ke penggarap." else "Selesai. Bayaran sudah masuk ke Dompet.",
                    style = MaterialTheme.typography.titleSmall,
                    iconTint = StatusDone,
                    maxLines = 2,
                )
                val r = state.review
                if (r != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { n ->
                            Icon(
                                if (n <= r.stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = Amber40,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text("  dari ${r.posterName}", style = MaterialTheme.typography.titleSmall)
                    }
                    if (r.comment.isNotBlank()) Text("\"${r.comment}\"", style = MaterialTheme.typography.bodyMedium)
                } else if (isPoster) {
                    Button(onClick = { vm.open(ProgressDialog.RATE) }, modifier = Modifier.fillMaxWidth()) { IconLabel(Icons.Outlined.StarBorder, "Beri rating penggarap") }
                } else {
                    Text("Belum ada rating dari pemberi tugas.", style = MaterialTheme.typography.bodySmall)
                }
            }

            else -> Unit
        }
        if (task.status == TaskStatus.SUBMITTED || task.status == TaskStatus.REVISION) {
            TextButton(onClick = { vm.open(ProgressDialog.DISPUTE) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ada masalah? Ajukan sengketa")
            }
        }
    }
}

@Composable
private fun ConfirmDialog(d: ProgressDialog, task: Task?, state: TaskProgressUiState, vm: TaskProgressViewModel) {
    val net = task?.let { FeeCalculator.netForWorker(it.pay, it.feePercent) } ?: 0L
    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) vm.closeDialog() },
        title = {
            Text(
                when (d) {
                    ProgressDialog.APPROVE -> "Setujui hasil kerja?"
                    ProgressDialog.REVISION -> "Minta revisi"
                    ProgressDialog.CLAIM -> "Klaim pembayaran?"
                    ProgressDialog.DISPUTE -> "Ajukan sengketa"
                    ProgressDialog.RATE -> "Beri rating"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (d) {
                    ProgressDialog.APPROVE -> Text("${formatRupiah(net)} akan diteruskan ke penggarap. Tindakan ini tidak bisa dibatalkan.")
                    ProgressDialog.CLAIM -> Text("${formatRupiah(net)} akan masuk ke Dompetmu.")
                    ProgressDialog.DISPUTE -> {
                        Text(
                            "Admin akan memutus apakah dana ke penggarap, kembali ke pemberi tugas, atau dibagi. Ajukan hanya kalau tidak bisa diselesaikan lewat revisi.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedTextField(
                            value = state.revisionNote, onValueChange = vm::onRevisionNote,
                            label = { Text("Jelaskan masalahnya") },
                            minLines = 3, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    ProgressDialog.RATE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..5).forEach { n ->
                                TextButton(onClick = { vm.onStars(n) }) {
                                    Icon(
                                        if (n <= state.stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "$n bintang",
                                        tint = Amber40,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = state.revisionNote, onValueChange = vm::onRevisionNote,
                            label = { Text("Ulasan (opsional)") },
                            minLines = 2, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    ProgressDialog.REVISION -> OutlinedTextField(
                        value = state.revisionNote, onValueChange = vm::onRevisionNote,
                        label = { Text("Apa yang perlu diperbaiki?") },
                        minLines = 3, modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = vm::confirm, enabled = !state.isSubmitting) {
                Text(if (state.isSubmitting) "Memproses..." else "Ya, lanjutkan")
            }
        },
        dismissButton = { TextButton(onClick = vm::closeDialog, enabled = !state.isSubmitting) { Text("Batal") } },
    )
}
