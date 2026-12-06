package com.aibot.serabutin.feature.taskfeed

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.StatusChip
import com.aibot.serabutin.core.util.formatDuration
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.ApplicationStatus
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.aibot.serabutin.feature.profile.Avatar
import com.aibot.serabutin.ui.theme.StatusDone

private val DetailCardShape = RoundedCornerShape(16.dp)

/**
 * Detail tugas: status dan kategori, judul, bayaran, kisi info (mulai, lokasi, durasi, keamanan),
 * pemberi tugas, deskripsi (bisa disalin dan dibuka penuh), lampiran, yang kamu terima, lalu tombol aksi di bawah.
 */
@Composable
fun TaskDetailScreen(
    onBack: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    viewModel: TaskDetailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val task = state.task
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        // ---------- bilah atas ----------
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali") }
            Text("Detail Tugas", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            if (task != null) {
                IconButton(onClick = {
                    val text = "${task.title}\nBayaran ${formatRupiah(task.pay)} di Serabut.in"
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, "Bagikan tugas"))
                }) { Icon(Icons.Outlined.Share, contentDescription = "Bagikan") }
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }
        when {
            state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            task == null -> Text("Tugas tidak ditemukan atau sudah tidak terbuka.", modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp))
            else -> TaskDetailBody(state, task, viewModel, onOpenApplicants, onOpenProgress)
        }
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
    val side = Modifier.padding(horizontal = ScreenPadding)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflow by remember { mutableStateOf(false) }

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        // ---------- status + kategori ----------
        Row(side.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusChip(task.status)
            Text(task.category, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(task.title, style = MaterialTheme.typography.headlineMedium, modifier = side.padding(top = 12.dp))
        Row(side.padding(top = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(formatRupiah(task.pay), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("bayaran", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }

        // ---------- kisi info 2 x 2 ----------
        Column(side.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile(Icons.Outlined.CalendarMonth, "Mulai", formatDate(task.startAt), formatTime(task.startAt))
                if (task.type == TaskType.ONLINE) {
                    InfoTile(Icons.Outlined.Wifi, "Lokasi", "Online", "Dikerjakan dari mana saja")
                } else {
                    InfoTile(Icons.Outlined.Place, "Lokasi", "Tatap muka", task.address.orEmpty())
                }
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile(Icons.Outlined.Timer, "Durasi", formatDuration(task.durationMin), "Perkiraan pengerjaan")
                if (task.type == TaskType.ONSITE) {
                    InfoTile(Icons.Outlined.Shield, "Mode Aman", "Aktif", "Check-in, timer, dan kontak darurat")
                } else {
                    InfoTile(Icons.Outlined.Shield, "Pembayaran", "Ditahan aman", "Cair setelah hasil disetujui")
                }
            }
        }

        // ---------- pemberi tugas ----------
        Row(
            side.fillMaxWidth().padding(top = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(name = task.posterName, photoUrl = null, size = 44)
            Column(Modifier.weight(1f)) {
                Text(task.posterName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Pemberi tugas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LevelBadge(task.posterLevel)
        }

        // ---------- deskripsi ----------
        Row(side.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Deskripsi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Surface(
                onClick = {
                    clipboard.setText(AnnotatedString(task.description))
                    Toast.makeText(context, "Deskripsi disalin", Toast.LENGTH_SHORT).show()
                },
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Salin", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Text(
            task.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflow = it.hasVisualOverflow },
            modifier = side.padding(top = 8.dp),
        )
        if (overflow || expanded) {
            Row(
                side.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable { expanded = !expanded }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (expanded) "Tutup" else "Baca selengkapnya", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp),
                )
            }
        }

        // ---------- lampiran ----------
        if (task.photoUrls.isNotEmpty()) {
            Text("Lampiran", style = MaterialTheme.typography.titleMedium, modifier = side.padding(top = 24.dp, bottom = 10.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(task.photoUrls) { url -> RemoteImage(url, Modifier.size(140.dp).clip(DetailCardShape)) }
            }
        }

        // ---------- yang diterima penggarap ----------
        Column(
            side.fillMaxWidth().padding(top = 24.dp).clip(DetailCardShape).background(StatusDone.copy(alpha = 0.08f)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconText(Icons.Outlined.AccountBalanceWallet, "Penggarap menerima", style = MaterialTheme.typography.labelMedium, color = StatusDone, iconTint = StatusDone, iconSize = 16)
            Text(formatRupiah(FeeCalculator.netForWorker(task.pay, task.feePercent)), style = MaterialTheme.typography.headlineMedium)
            Text(
                "Setelah dipotong biaya layanan ${task.feePercent}%. Dana sudah ditahan di Serabut.in dan cair setelah hasil disetujui.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (task.type == TaskType.ONSITE) {
            Text(
                "Tugas tatap muka memakai Mode Aman: check-in di lokasi, timer, dan tombol kontak darurat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = side.padding(top = 12.dp),
            )
        }

        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = side.padding(top = 12.dp)) }
        if (!state.showApplyDialog) state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = side.padding(top = 12.dp))
        }
    }

    // ---------- tombol bawah: tergantung siapa yang membuka ----------
    val app = state.myApplication
    val btn = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp).height(48.dp)
    when {
        state.isMine && task.status == TaskStatus.OPEN -> Button(onClick = { onOpenApplicants(task.id) }, shape = CircleShape, modifier = btn) {
            Text("Lihat pelamar")
        }
        state.isMine || (state.me != null && task.workerId == state.me.uid) -> Button(onClick = { onOpenProgress(task.id) }, shape = CircleShape, modifier = btn) {
            Text("Lihat progres tugas")
        }
        app?.status == ApplicationStatus.ACCEPTED -> Button(onClick = { onOpenProgress(task.id) }, shape = CircleShape, modifier = btn) {
            IconLabel(Icons.Outlined.Celebration, "Kamu terpilih! Buka pengerjaan")
        }
        app != null -> Text(
            when (app.status) {
                ApplicationStatus.PENDING -> "Lamaran terkirim. Tunggu pemberi tugas memilih."
                ApplicationStatus.ACCEPTED -> "Kamu terpilih! Lihat di tab Aktivitas."
                ApplicationStatus.WITHDRAWN -> "Lamaran ditarik."
            },
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 16.dp),
        )
        task.status == TaskStatus.OPEN -> Button(onClick = viewModel::openApply, shape = CircleShape, modifier = btn) {
            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Lamar tugas ini")
        }
    }
}

/** Satu kotak info: ikon + label kecil, nilai tebal, keterangan. */
@Composable
private fun RowScope.InfoTile(icon: ImageVector, label: String, value: String, caption: String) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(DetailCardShape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, DetailCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconText(icon, label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, iconSize = 16)
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        if (caption.isNotBlank()) {
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val ID_LOCALE = java.util.Locale.forLanguageTag("id-ID")
private fun formatDate(millis: Long): String = java.text.SimpleDateFormat("d MMMM yyyy", ID_LOCALE).format(java.util.Date(millis))
private fun formatTime(millis: Long): String = java.text.SimpleDateFormat("HH.mm", ID_LOCALE).format(java.util.Date(millis))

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
