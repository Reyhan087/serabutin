package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.Icons
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.ListRow
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SectionHeader
import com.aibot.serabutin.core.util.formatRupiah
import androidx.compose.material.icons.outlined.Add
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.core.designsystem.categoryShortName
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bagian daftar yang dibuka dari menu Aktivitas. */
enum class MyTasksSection(val title: String, val subtitle: String) {
    POSTED("Tugas yang kamu pasang", "Draf, tugas terbuka, dan yang sedang dikerjakan orang lain."),
    REVIEW("Perlu ditinjau", "Hasil kerja yang menunggu persetujuanmu."),
    WORKING("Tugas yang kamu kerjakan", "Tugas yang kamu dapatkan dan sedang berjalan."),
    DONE("Tugas selesai", "Riwayat tugas yang sudah selesai, sebagai pemberi tugas maupun penggarap."),
    DISPUTES("Sengketa", "Masalah yang sedang atau sudah ditinjau admin."),
}

internal val FINISHED = setOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED, TaskStatus.RESOLVED)
internal val DISPUTE = setOf(TaskStatus.DISPUTED, TaskStatus.RESOLVED)

/** Daftar tugas untuk satu bagian Aktivitas. */
@Composable
fun MyTasksContent(
    section: MyTasksSection,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    viewModel: MyTasksViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    var confirmCancel by remember { mutableStateOf<Task?>(null) }
    val side = Modifier.padding(horizontal = ScreenPadding)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {

        (state.message ?: state.error)?.let { msg ->
            item {
                Row(
                    side.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::dismissMessage) { Text("OK") }
                }
            }
        }

        val posted = state.posted
        when (section) {
            MyTasksSection.POSTED, MyTasksSection.REVIEW -> {
                val list = if (section == MyTasksSection.REVIEW) posted?.filter { it.status == TaskStatus.SUBMITTED } else posted
                when {
                    list == null -> item { Loading() }
                    list.isEmpty() -> item {
                        EmptyText(
                            if (section == MyTasksSection.REVIEW) "Belum ada hasil kerja yang menunggu persetujuanmu."
                            else "Belum ada tugas. Tekan tombol + di bawah untuk membuat tugas pertamamu.",
                            side,
                        )
                    }
                    else -> {
                        item { Hairline(side) }
                        items(list, key = { it.id }) { task ->
                            PostedTaskRow(
                                task = task,
                                busy = state.busyTaskId == task.id,
                                onPublish = { viewModel.publish(task.id) },
                                onCancel = { confirmCancel = task },
                                onDelete = { viewModel.deleteDraft(task.id) },
                                onApplicants = { onOpenApplicants(task.id) },
                                onProgress = { onOpenProgress(task.id) },
                            )
                            Hairline(side)
                        }
                    }
                }
            }
            else -> {
                val list = when (section) {
                    MyTasksSection.WORKING -> state.working.filter { it.status !in FINISHED }
                    MyTasksSection.DONE -> (posted.orEmpty() + state.working).filter { it.status == TaskStatus.COMPLETED }.distinctBy { it.id }
                    else -> (posted.orEmpty() + state.working).filter { it.status in DISPUTE }.distinctBy { it.id }
                }
                val empty = when (section) {
                    MyTasksSection.WORKING -> "Belum ada. Lamar tugas di tab Cari, tugas yang kamu dapatkan muncul di sini."
                    MyTasksSection.DONE -> "Belum ada tugas yang selesai."
                    else -> "Tidak ada sengketa. Semoga tetap begitu."
                }
                if (list.isEmpty()) {
                    item { EmptyText(empty, side) }
                } else {
                    item { Hairline(side) }
                    items(list, key = { "w-" + it.id }) { task ->
                        TaskCard(task, onClick = { onOpenProgress(task.id) }, showStatus = true)
                    }
                }
            }
        }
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
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun EmptyText(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

/** Tugas yang saya pasang: baris tanpa kartu, aksi kecil di bawah. */
@Composable
private fun PostedTaskRow(
    task: Task,
    busy: Boolean,
    onPublish: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onApplicants: () -> Unit,
    onProgress: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                task.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            StatusChip(task.status)
        }
        Text(
            "${categoryShortName(task.category)} · ${if (task.type == TaskType.ONLINE) "Online" else "Tatap muka"} · ${DATE_FORMAT.format(Date(task.startAt))}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(formatRupiah(task.pay), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)

        val small = PaddingValues(horizontal = 14.dp)
        val h = Modifier.height(36.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            when (task.status) {
                TaskStatus.DRAFT -> {
                    Button(onClick = onPublish, enabled = !busy, contentPadding = small, modifier = h) { Text("Terbitkan") }
                    OutlinedButton(onClick = onDelete, enabled = !busy, contentPadding = small, modifier = h) { Text("Hapus") }
                }
                TaskStatus.OPEN -> {
                    Button(onClick = onApplicants, enabled = !busy, contentPadding = small, modifier = h) { Text("Lihat pelamar") }
                    OutlinedButton(onClick = onCancel, enabled = !busy, contentPadding = small, modifier = h) { Text("Batalkan") }
                }
                TaskStatus.CANCELLED -> Unit
                TaskStatus.SUBMITTED -> Button(onClick = onProgress, contentPadding = small, modifier = h) { Text("Tinjau hasil") }
                else -> OutlinedButton(onClick = onProgress, contentPadding = small, modifier = h) { Text("Lihat progres") }
            }
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    }
}

private val DATE_FORMAT = SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("id-ID"))
