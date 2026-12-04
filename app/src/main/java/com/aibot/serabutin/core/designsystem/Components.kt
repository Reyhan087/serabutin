package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.domain.model.TaskStatus

// Komponen bersama. Tema (warna, tipografi) tetap di ui/theme bawaan template.

@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
    AssistChip(onClick = {}, label = { Text("L$level") }, modifier = modifier)
}

@Composable
fun StatusChip(status: TaskStatus, modifier: Modifier = Modifier) {
    AssistChip(onClick = {}, label = { Text(status.label) }, modifier = modifier.padding(end = 4.dp))
}

/** Kartu tugas untuk Beranda dan daftar lain. */
@Composable
fun TaskCard(
    task: com.aibot.serabutin.domain.model.Task,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatus: Boolean = false,
) {
    androidx.compose.material3.Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showStatus) StatusChip(task.status)
            }
            Text(
                "${task.category} · ${if (task.type == TaskType.ONLINE) "Online" else "Tatap muka"}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (task.type == TaskType.ONSITE && !task.address.isNullOrBlank()) {
                Text("📍 ${task.address}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("🗓 ${formatDateTime(task.startAt)}", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatRupiah(task.pay), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${task.posterName} · L${task.posterLevel}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
