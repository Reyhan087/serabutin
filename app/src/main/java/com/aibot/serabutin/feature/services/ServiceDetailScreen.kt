package com.aibot.serabutin.feature.services

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconChip
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.data.repository.REPORT_REASONS
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.ServicePackage
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.LevelRules
import com.aibot.serabutin.feature.profile.Avatar
import com.aibot.serabutin.ui.theme.Sky50
import kotlinx.coroutines.launch
import java.util.Locale

private val CardShape = RoundedCornerShape(16.dp)

/**
 * Detail jasa: kategori dan mode, judul, penyedia, ringkasan (harga, estimasi, lokasi, portofolio),
 * pilihan paket dengan tombol pesan, portofolio, deskripsi, persiapan, alur transaksi aman, dan tombol laporkan.
 */
@Composable
fun ServiceDetailScreen(
    onBack: () -> Unit,
    onOrder: (serviceId: String, packageIndex: Int) -> Unit,
    onEdit: (String) -> Unit,
    onRequestOffer: (String) -> Unit = {},
    vm: ServiceDetailViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val s = state.service
    val context = LocalContext.current

    state.reportMessage?.let { msg ->
        LaunchedEffect(msg) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.reportMessageShown()
        }
    }

    Column(Modifier.fillMaxSize()) {
        // ---------- bilah atas ----------
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali") }
            Text("Detail Jasa", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            if (s != null) {
                IconButton(onClick = {
                    val text = "${s.title}\nMulai dari ${formatRupiah(s.priceFrom)} di Serabut.in"
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, "Bagikan jasa"))
                }) { Icon(Icons.Outlined.Share, contentDescription = "Bagikan") }
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            s == null -> Text("Jasa ini tidak tersedia lagi.", modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp))
            else -> {
                DetailContent(
                    s = s,
                    state = state,
                    onOrder = onOrder,
                    onRequestOffer = onRequestOffer,
                    onReport = vm::openReport,
                    modifier = Modifier.weight(1f),
                )
                if (state.isMine) {
                    OutlinedButton(
                        onClick = { onEdit(s.id) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp).height(48.dp),
                    ) { Text("Ubah jasa") }
                }
            }
        }
    }

    if (state.showReport) {
        ReportDialog(
            reason = state.reportReason,
            detail = state.reportDetail,
            sending = state.isReporting,
            error = state.reportError,
            onReason = vm::onReportReason,
            onDetail = vm::onReportDetail,
            onSend = vm::sendReport,
            onDismiss = vm::closeReport,
        )
    }
}

@Composable
private fun DetailContent(
    s: Service,
    state: ServiceDetailState,
    onOrder: (String, Int) -> Unit,
    onRequestOffer: (String) -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val side = Modifier.padding(horizontal = ScreenPadding)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var portfolioY by remember { mutableFloatStateOf(0f) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val packages = s.activePackages
    val cheapest = packages.minByOrNull { it.price }

    Column(modifier.verticalScroll(scroll).padding(bottom = 24.dp)) {
        // ---------- kategori + mode ----------
        Row(side.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val cat = categoryStyle(s.category)
            Row(
                Modifier.clip(CircleShape).background(Sky50).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(cat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(s.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.weight(1f))
            IconText(
                if (s.type == TaskType.ONLINE) Icons.Outlined.Wifi else Icons.Outlined.LocationOn,
                if (s.type == TaskType.ONLINE) "Online" else "Tatap muka",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                iconSize = 16,
            )
        }

        Text(s.title, style = MaterialTheme.typography.headlineMedium, modifier = side.padding(top = 16.dp))

        if (!s.active) {
            Text(
                "Jasa ini sedang nonaktif dan tidak muncul di pencarian.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = side.padding(top = 8.dp),
            )
        }

        // ---------- penyedia jasa ----------
        val owner = state.owner
        Row(
            side.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(name = s.ownerName, photoUrl = owner?.photoUrl ?: s.ownerPhotoUrl, size = 44)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.ownerName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (owner != null) {
                    val rating = if (owner.ratingCount == 0L) "Belum ada ulasan"
                    else String.format(Locale("id", "ID"), "%.1f (%d ulasan)", owner.ratingSum.toDouble() / owner.ratingCount, owner.ratingCount)
                    IconText(
                        Icons.Outlined.Star, "$rating · ${owner.tasksCompleted} tugas selesai",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconTint = com.aibot.serabutin.ui.theme.Amber40,
                        iconSize = 16,
                    )
                }
            }
            LevelBadge(owner?.let { LevelRules.displayLevel(it) } ?: s.ownerLevel)
        }

        // ---------- ringkasan ----------
        Column(
            side.fillMaxWidth().padding(top = 20.dp).clip(CardShape).background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CardShape),
        ) {
            InfoRow(Icons.Outlined.Payments, "Mulai dari") {
                Text(formatRupiah(s.priceFrom), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            cheapest?.estimate?.takeIf { it.isNotBlank() }?.let { est ->
                Hairline(Modifier.padding(horizontal = 16.dp))
                InfoRow(Icons.Outlined.Schedule, "Estimasi") { InfoValue(est) }
            }
            Hairline(Modifier.padding(horizontal = 16.dp))
            InfoRow(Icons.Outlined.LocationOn, "Lokasi") { InfoValue(s.place()) }
            if (s.photoUrls.isNotEmpty()) {
                Hairline(Modifier.padding(horizontal = 16.dp))
                InfoRow(
                    Icons.Outlined.Image, "Portofolio",
                    onClick = { scope.launch { scroll.animateScrollTo(portfolioY.toInt()) } },
                ) {
                    InfoValue("${s.photoUrls.size} foto")
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
                }
            }
        }

        // ---------- paket + pesan ----------
        if (packages.isNotEmpty()) {
            Column(
                side.fillMaxWidth().padding(top = 16.dp).clip(CardShape).background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CardShape)
                    .padding(16.dp),
            ) {
                Text("Pilih paket", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Harga sudah pasti, tanpa tawar. Penyedia jasa mengonfirmasi dulu sebelum mulai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
                packages.forEachIndexed { i, p ->
                    Hairline()
                    PackageOption(p, selected = selected == i, onClick = { selected = i })
                }
                if (s.briefQuestions.isNotEmpty() && !state.isMine) {
                    Text(
                        "Ada ${s.briefQuestions.size} pertanyaan singkat yang perlu kamu jawab saat memesan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (!state.isMine) {
                    val pkg = packages.getOrNull(selected)
                    Button(
                        onClick = { onOrder(s.id, selected) },
                        enabled = s.active,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp),
                    ) {
                        Text(if (pkg != null) "Pesan ${pkg.name}" else "Pesan jasa", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (s.active) CustomOfferLink { onRequestOffer(s.id) }
                }
            }
        }

        // ---------- portofolio ----------
        if (s.photoUrls.isNotEmpty()) {
            SectionTitle("Portofolio", Modifier.onGloballyPositioned { portfolioY = it.positionInParent().y })
            LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(s.photoUrls) { url ->
                    RemoteImage(url, Modifier.size(168.dp).clip(CardShape))
                }
            }
        }

        SectionTitle("Tentang jasa ini")
        Text(s.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = side)

        if (s.prepNote.isNotBlank()) {
            SectionTitle("Yang perlu kamu siapkan")
            Text(s.prepNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = side)
        }

        SafeSteps(side.padding(top = 24.dp))

        if (!state.isMine) {
            Surface(
                onClick = onReport,
                shape = CardShape,
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = side.fillMaxWidth().padding(top = 12.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (state.hasReported) "Kamu sudah melaporkan jasa ini" else "Laporkan jasa ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

/** "Kebutuhanmu beda dari paket di atas? Minta penawaran custom" di bawah tombol pesan. */
@Composable
private fun CustomOfferLink(onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Kebutuhanmu beda dari paket di atas?",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Minta penawaran custom", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 28.dp, bottom = 10.dp),
    )
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, onClick: (() -> Unit)? = null, value: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        value()
    }
}

@Composable
private fun InfoValue(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Satu paket: tanda pilih di kiri, nama, harga, estimasi/revisi, dan isi paket. */
@Composable
private fun PackageOption(p: ServicePackage, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = if (selected) "Dipilih" else null,
            tint = if (selected) primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, color = if (selected) primary else MaterialTheme.colorScheme.onSurface)
            Text(formatRupiah(p.price), style = MaterialTheme.typography.titleMedium, color = if (selected) primary else MaterialTheme.colorScheme.onSurface)
            if (p.description.isNotBlank()) {
                Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val meta = listOfNotNull(
                p.estimate.takeIf { it.isNotBlank() },
                p.revisions?.let { "$it kali revisi" },
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                IconText(Icons.Outlined.Schedule, meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, iconSize = 14)
            }
            // Isi paket hanya dibuka untuk paket yang dipilih supaya daftar tetap ringkas.
            if (selected) {
                p.includes.forEach { item ->
                    IconText(Icons.Outlined.CheckCircle, item, style = MaterialTheme.typography.bodySmall, iconSize = 14, maxLines = 2)
                }
            }
        }
    }
}

/** Alur transaksi aman dalam empat langkah bernomor. */
@Composable
private fun SafeSteps(modifier: Modifier = Modifier) {
    val steps = listOf(
        "Pilih paket yang sesuai kebutuhanmu.",
        "Pesan, lalu penyedia jasa mendapat notifikasi dan melamar tugasmu.",
        "Terima lamarannya. Bayaran ditahan aman selama dikerjakan.",
        "Dana cair ke penyedia jasa setelah kamu menyetujui hasilnya.",
    )
    Column(
        modifier.fillMaxWidth().clip(CardShape).background(Sky50).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconText(Icons.Outlined.Shield, "Transaksi aman di Serabut.in", style = MaterialTheme.typography.titleSmall, iconSize = 20)
        steps.forEachIndexed { i, text ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Dialog laporan: pilih alasan (wajib), cerita detail (opsional), lalu kirim ke admin. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportDialog(
    reason: String?,
    detail: String,
    sending: Boolean,
    error: String?,
    onReason: (String) -> Unit,
    onDetail: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Laporkan jasa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Pilih alasan yang paling sesuai. Laporanmu akan ditinjau admin Serabut.in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    REPORT_REASONS.forEach { r -> IconChip(r, null, selected = reason == r, onClick = { onReason(r) }) }
                }
                OutlinedTextField(
                    value = detail,
                    onValueChange = onDetail,
                    placeholder = { Text("Ceritakan detailnya (opsional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = onSend, enabled = reason != null && !sending, shape = CircleShape) {
                Text(if (sending) "Mengirim…" else "Kirim laporan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !sending) { Text("Batal") } },
    )
}
