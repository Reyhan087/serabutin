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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import com.aibot.serabutin.core.util.formatRupiahShort
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.aibot.serabutin.domain.model.TaskType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Verified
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

/** Kotak ikon kategori di kiri kartu tugas. */
@Composable
fun CategoryTile(category: String, modifier: Modifier = Modifier, size: Int = 76, showLabel: Boolean = true) {
    val st = categoryStyle(category)
    Surface(shape = RoundedCornerShape(14.dp), color = st.tint.copy(alpha = 0.16f), modifier = modifier.size(size.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            androidx.compose.material3.Icon(st.icon, contentDescription = null, tint = st.tint, modifier = Modifier.size(if (size >= 70) 30.dp else 24.dp))
            if (showLabel) {
                Text(
                    categoryShortName(category),
                    style = MaterialTheme.typography.labelSmall,
                    color = st.tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MetaLine(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    IconText(icon, text, modifier = modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, iconSize = 14)
}

/** Ikon kecil berwarna + teks dalam satu baris (pengganti emoji di depan teks). */
@Composable
fun IconText(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Int = 18,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(iconSize.dp))
        Text(text, style = style, color = color, fontWeight = fontWeight, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/** Isi tombol: ikon kecil + teks. Dipakai di dalam Button { ... }. */
@Composable
fun IconLabel(icon: ImageVector, text: String) {
    androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
    Text(text)
}

/** Tombol kembali bergaya iOS: panah + "Kembali". */
@Composable
fun BackButton(onClick: () -> Unit, label: String = "Kembali", enabled: Boolean = true) {
    androidx.compose.material3.TextButton(onClick = onClick, enabled = enabled, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
        androidx.compose.material3.Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(26.dp))
        Text(label)
    }
}

/** Kartu tugas untuk daftar (Beranda "Baru diposting", Tugas Saya). */
@Composable
fun TaskCard(
    task: com.aibot.serabutin.domain.model.Task,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatus: Boolean = false,
) {
    androidx.compose.material3.Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryTile(task.category)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatRupiahShort(FeeCalculator.netForWorker(task.pay, task.feePercent)),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(" buat kamu", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (showStatus) StatusChip(task.status)
                }
                Row {
                    MetaLine(Icons.Outlined.Place, if (task.type == TaskType.ONLINE) "Remote" else task.address.orEmpty(), Modifier.weight(1f))
                    MetaLine(Icons.Outlined.Schedule, timeAgo(task.createdAt))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MetaLine(Icons.Outlined.Person, task.posterName, Modifier.weight(1f, fill = false))
                    if (task.posterLevel >= 2) {
                        IconText(
                            Icons.Rounded.Verified,
                            "Terverifikasi",
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            iconSize = 14,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/** Kartu tugas kecil untuk baris geser ("Peluang buat kamu"). */
@Composable
fun TaskCardCompact(task: com.aibot.serabutin.domain.model.Task, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val st = categoryStyle(task.category)
    androidx.compose.material3.Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.width(240.dp),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(st.tint.copy(alpha = 0.16f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                androidx.compose.material3.Icon(st.icon, contentDescription = null, tint = st.tint, modifier = Modifier.size(18.dp))
                Text(categoryShortName(task.category), style = MaterialTheme.typography.labelLarge, color = st.tint, modifier = Modifier.weight(1f))
                Text(if (task.type == TaskType.ONLINE) "Online" else "Tatap muka", style = MaterialTheme.typography.labelSmall)
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatRupiahShort(FeeCalculator.netForWorker(task.pay, task.feePercent)) + " buat kamu",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                MetaLine(Icons.Outlined.Place, if (task.type == TaskType.ONLINE) "Remote" else task.address.orEmpty())
                MetaLine(Icons.Outlined.Schedule, timeAgo(task.createdAt))
                MetaLine(Icons.Outlined.Person, task.posterName)
            }
        }
    }
}
