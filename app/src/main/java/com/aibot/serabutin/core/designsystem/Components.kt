package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusMuted
import com.aibot.serabutin.ui.theme.StatusOpen
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress
import com.aibot.serabutin.ui.theme.StatusReview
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.domain.model.TaskStatus

// Komponen bersama. Tema (warna, tipografi) tetap di ui/theme bawaan template.

/** Lencana level L1/L2/L3. */
@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
    val (bg, fg) = when (level) {
        3 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Pill(text = if (level >= 2) "L$level ✓" else "L$level", bg = bg, fg = fg, modifier = modifier)
}

/** Chip status tugas, warnanya beda per status. */
@Composable
fun StatusChip(status: TaskStatus, modifier: Modifier = Modifier) {
    val c = when (status) {
        TaskStatus.OPEN -> StatusOpen
        TaskStatus.IN_PROGRESS, TaskStatus.REVISION -> StatusProgress
        TaskStatus.SUBMITTED -> StatusReview
        TaskStatus.COMPLETED, TaskStatus.RESOLVED -> StatusDone
        TaskStatus.DISPUTED -> StatusProblem
        TaskStatus.DRAFT, TaskStatus.CANCELLED -> StatusMuted
    }
    Pill(text = status.label, bg = c.copy(alpha = 0.15f), fg = c, modifier = modifier)
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(50), color = bg, modifier = modifier) {
        Text(
            text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Logo teks Serabut.in: kotak "S" + tulisan dengan ".in" berwarna oranye. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier, big: Boolean = true) {
    val box = if (big) 56.dp else 36.dp
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(box)) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "S",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("Serabut") }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary)) { append(".in") }
            },
            style = if (big) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
    }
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
