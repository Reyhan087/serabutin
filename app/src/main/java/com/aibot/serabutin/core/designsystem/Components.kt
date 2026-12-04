package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import com.aibot.serabutin.R
import com.aibot.serabutin.ui.theme.Sky100
import com.aibot.serabutin.ui.theme.Sky200
import com.aibot.serabutin.ui.theme.Sky50
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.util.formatRupiahShort
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusMuted
import com.aibot.serabutin.ui.theme.StatusOpen
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress
import com.aibot.serabutin.ui.theme.StatusReview

// Komponen bersama. Prinsip: latar putih, pemisah garis tipis, satu warna aksen (primary),
// ikon dari satu set (Material Outlined), teks tebal hanya untuk judul dan angka penting.

/** Jarak tepi layar yang dipakai semua halaman. */
val ScreenPadding: Dp = 20.dp

// ---------------------------------------------------------------- struktur halaman

/** Judul halaman tab (Tugas, Dompet, Profil). Opsional aksi di kanan. */
@Composable
fun PageHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = ScreenPadding, end = ScreenPadding - 8.dp, top = 16.dp, bottom = 8.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Judul bagian di dalam halaman, dengan aksi teks opsional ("Reset", "Lihat semua"). */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    accent: Boolean = false,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (accent) {
            // garis aksen kecil di kiri judul (dipakai selektif di Beranda)
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .size(width = 4.dp, height = 18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (action != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(action, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Garis pemisah tipis; [inset] untuk menjorok di bawah ikon. */
@Composable
fun Hairline(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    HorizontalDivider(modifier.padding(start = inset), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** Wadah ikon: kotak membulat berisi abu lembut, ikon berwarna primary. */
@Composable
fun IconWell(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    selected: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary,
    soft: Boolean = false,
) {
    val shape = RoundedCornerShape(size * 0.3f)
    val fill = when {
        selected -> Modifier.background(MaterialTheme.colorScheme.primary, shape)
        // varian lembut: gradasi putih → biru muda + garis tipis, untuk latar abstrak Beranda
        soft -> Modifier
            .background(Brush.verticalGradient(listOf(Color.White, Sky50)), shape)
            .border(1.dp, Sky100, shape)
        else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape)
    }
    Box(
        modifier
            .size(size)
            .clip(shape)
            .then(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Color.White else tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Baris daftar ala pengaturan: ikon, judul, keterangan, panah. */
@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = Color.Unspecified,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    showChevron: Boolean = true,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconWell(icon, size = 36.dp, tint = iconTint)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showChevron) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

// ---------------------------------------------------------------- lencana & label

/** Lencana level L1/L2/L3. */
@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
    val (bg, fg) = when (level) {
        1 -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) to MaterialTheme.colorScheme.primary
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg, modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (level >= 2) Icon(Icons.Outlined.Verified, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text("Level $level", color = fg, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Status tugas: titik berwarna + label. Ringan, tidak berupa kapsul tebal. */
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
    Surface(shape = RoundedCornerShape(6.dp), color = c.copy(alpha = 0.10f), modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(c))
            Text(status.label, color = c, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Logo teks Serabut.in. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier, big: Boolean = true) {
    val box = if (big) 52.dp else 34.dp
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(if (big) 14.dp else 10.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(box)) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "S",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                )
            }
        }
        Text(
            buildAnnotatedString {
                append("Serabut")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(".in") }
            },
            style = if (big) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
        )
    }
}

/** Kotak ikon kategori (dipakai di daftar tugas). */
@Composable
fun CategoryTile(category: String, modifier: Modifier = Modifier, size: Int = 44, showLabel: Boolean = false) {
    IconWell(categoryStyle(category).icon, modifier = modifier, size = size.dp)
}

// ---------------------------------------------------------------- baris ikon + teks

@Composable
private fun MetaLine(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    IconText(
        icon, text, modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        iconSize = 14,
    )
}

/** Ikon kecil + teks dalam satu baris. */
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
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(iconSize.dp))
        Text(text, style = style, color = color, fontWeight = fontWeight, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/** Isi tombol: ikon kecil + teks. Dipakai di dalam Button { ... }. */
@Composable
fun IconLabel(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(text)
}

/** Tombol kembali: chevron + "Kembali". */
@Composable
fun BackButton(onClick: () -> Unit, label: String = "Kembali", enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(start = 0.dp, end = 12.dp)) {
        Icon(Icons.Outlined.ChevronLeft, contentDescription = null, modifier = Modifier.size(24.dp))
        Text(label)
    }
}

// ---------------------------------------------------------------- tugas

private fun Task.place(): String = if (type == TaskType.ONLINE) "Online" else address.orEmpty().ifBlank { "Tatap muka" }

/**
 * Baris tugas untuk daftar (Beranda, Tugas Saya): tanpa kartu, dipisah garis tipis.
 * Kiri ikon kategori, tengah judul + info, kanan bayaran bersih untuk penggarap.
 */
@Composable
fun TaskCard(
    task: Task,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatus: Boolean = false,
    showDivider: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = ScreenPadding, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CategoryTile(task.category)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        formatRupiahShort(FeeCalculator.netForWorker(task.pay, task.feePercent)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "${categoryShortName(task.category)} · ${task.place()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.posterName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (task.posterLevel >= 2) {
                        Icon(
                            Icons.Outlined.Verified,
                            contentDescription = "Terverifikasi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp).size(13.dp),
                        )
                    }
                    Text(
                        "  ·  ${timeAgo(task.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    if (showStatus) StatusChip(task.status)
                }
            }
        }
        if (showDivider) Hairline(Modifier.padding(end = ScreenPadding), inset = ScreenPadding + 58.dp)
    }
}

/** Kartu tugas ringkas untuk baris geser ("Peluang buat kamu"): putih, garis biru muda, aksen pojok. */
@Composable
fun TaskCardCompact(task: Task, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Sky100),
        modifier = modifier
            .width(220.dp)
            .shadow(elevation = 3.dp, shape = shape, ambientColor = Sky200, spotColor = Sky200),
    ) {
        Box {
            Image(
                painterResource(R.drawable.bg_card_corner),
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).size(64.dp),
            )
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconWell(categoryStyle(task.category).icon, size = 28.dp, soft = true)
                    Text(
                        categoryShortName(task.category),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    task.place() + " · " + timeAgo(task.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatRupiahShort(FeeCalculator.netForWorker(task.pay, task.feePercent)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
