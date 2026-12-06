package com.aibot.serabutin.feature.admin

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.pressClickable
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.feature.taskfeed.PagerDots
import com.aibot.serabutin.ui.theme.Background
import com.aibot.serabutin.ui.theme.Sky50
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale

private val ID = Locale.forLanguageTag("id-ID")

/** Satu entri "Masuk terbaru": pengajuan verifikasi, sengketa, atau penarikan. */
private data class IncomingItem(val tab: AdminTab, val title: String, val subtitle: String, val at: Long)

private data class AdminTip(val icon: ImageVector, val title: String, val body: String)

private val TIPS = listOf(
    AdminTip(Icons.Outlined.Badge, "Cek verifikasi", "Nama di KTP harus sama dengan nama akun, dan wajah selfie cocok dengan foto KTP."),
    AdminTip(Icons.AutoMirrored.Outlined.FactCheck, "Putus sengketa", "Lihat bukti kerja dan log Mode Aman dulu, lalu tulis alasan keputusan yang jelas."),
    AdminTip(Icons.AutoMirrored.Outlined.ReceiptLong, "Proses penarikan", "Transfer manual di luar aplikasi dulu, baru tandai selesai. Tolak kalau data rekening salah."),
    AdminTip(Icons.Outlined.Flag, "Tinjau laporan jasa", "Hapus jasa hanya kalau laporan terbukti, misalnya penipuan atau mengajak transaksi di luar aplikasi."),
)

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

private fun Long.toDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

/**
 * Ringkasan konsol admin, bergaya Beranda: header biru dengan total yang menunggu, empat antrian,
 * kalender minggu ini (titik = ada yang masuk), pengingat yang bisa digeser, dan daftar masuk terbaru.
 * Hanya membaca data antrian yang sudah ada; tidak ada data baru.
 */
@Composable
internal fun SummarySection(
    onOpen: (AdminTab) -> Unit,
    verification: AdminViewModel = viewModel(),
    disputes: AdminDisputesViewModel = viewModel(),
    withdrawals: AdminWithdrawalsViewModel = viewModel(),
    reports: AdminReportsViewModel = viewModel(),
    account: AdminAccountViewModel = viewModel(),
) {
    val v by verification.state.collectAsState()
    val d by disputes.state.collectAsState()
    val w by withdrawals.state.collectAsState()
    val r by reports.state.collectAsState()
    val name by account.name.collectAsState()

    // Status bar biru seperti Beranda: ikon jam/baterai jadi putih selama Ringkasan tampil.
    val view = LocalView.current
    DisposableEffect(Unit) {
        val controller = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose { controller?.isAppearanceLightStatusBars = true }
    }

    val counts = listOf(v.pending?.size, d.open?.size, w.pending?.size, r.open?.size)
    val total = if (counts.any { it == null }) null else counts.sumOf { it ?: 0 }
    val incoming = remember(v.pending, d.open, w.pending, r.open) {
        buildList {
            v.pending.orEmpty().forEach { add(IncomingItem(AdminTab.VERIFICATION, it.displayName.ifBlank { "Pengguna" }, "Verifikasi · ${it.city}", it.submittedAt)) }
            d.open.orEmpty().forEach { add(IncomingItem(AdminTab.DISPUTES, it.taskTitle.ifBlank { "Sengketa" }, "Sengketa · oleh ${it.openedByName}", it.createdAt)) }
            w.pending.orEmpty().forEach { add(IncomingItem(AdminTab.WITHDRAWALS, it.name, "Penarikan · ${formatRupiah(it.amount)} ke ${it.method}", it.createdAt)) }
            r.open.orEmpty().forEach { add(IncomingItem(AdminTab.REPORTS, it.serviceTitle, "Laporan · ${it.reason}", it.createdAt)) }
        }.sortedByDescending { it.at }
    }
    val firstQueue = listOf(AdminTab.VERIFICATION, AdminTab.DISPUTES, AdminTab.WITHDRAWALS, AdminTab.REPORTS)
        .zip(counts).firstOrNull { (it.second ?: 0) > 0 }?.first ?: AdminTab.VERIFICATION

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SummaryHeader(
                name = name ?: "Admin",
                total = total,
                onOpenAccount = { onOpen(AdminTab.ACCOUNT) },
                onOpenQueue = { onOpen(firstQueue) },
            )
        }
        item {
            // Empat antrian dalam kisi 2 x 2.
            Column(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QueueTile(AdminTab.VERIFICATION, counts[0], onOpen)
                    QueueTile(AdminTab.DISPUTES, counts[1], onOpen)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QueueTile(AdminTab.WITHDRAWALS, counts[2], onOpen)
                    QueueTile(AdminTab.REPORTS, counts[3], onOpen)
                }
            }
        }
        item {
            val totalWithdraw = w.pending.orEmpty().sumOf { it.amount }
            if (totalWithdraw > 0) {
                Text(
                    "Dana penarikan yang perlu ditransfer: ${formatRupiah(totalWithdraw)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 10.dp),
                )
            }
        }
        item { SectionTitle("Kalender") }
        item { WeekCalendar(incoming.map { it.at.toDate() }) }
        item { SectionTitle("Pengingat") }
        item { TipsCarousel() }
        item { SectionTitle("Masuk terbaru") }
        val recent = incoming.take(5)
        if (recent.isEmpty()) {
            item {
                Text(
                    if (total == null) "Memuat…" else "Belum ada yang masuk. Semua antrian beres.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }
        } else {
            itemsIndexed(recent) { i, item ->
                IncomingRow(item, onClick = { onOpen(item.tab) })
                if (i < recent.lastIndex) Hairline(Modifier.padding(horizontal = ScreenPadding), inset = 50.dp)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 24.dp, bottom = 12.dp),
    )
}

/** Header biru: sapaan + nama, tombol akun, lalu kartu tembus pandang berisi total yang menunggu. */
@Composable
private fun SummaryHeader(name: String, total: Int?, onOpenAccount: () -> Unit, onOpenQueue: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().background(primary)) {
        Column(Modifier.fillMaxWidth().padding(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 44.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${greeting()} · Konsol Admin", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    Text(name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpenAccount) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = "Buka akun", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenQueue)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Menunggu ditangani", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    Text(
                        when (total) { null -> "…"; 0 -> "Semua beres"; else -> "$total item" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Row(
                    Modifier.clip(CircleShape).background(Color.White).padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Lihat antrian", style = MaterialTheme.typography.labelMedium, color = primary)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        // Lengkung lembaran di bawah header (warna latar halaman), sama seperti Beranda.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(24.dp)
                .background(Background, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        )
    }
}

/** Kotak antrian: ikon, jumlah, nama antrian. */
@Composable
private fun RowScope.QueueTile(tab: AdminTab, count: Int?, onOpen: (AdminTab) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.weight(1f).pressClickable { onOpen(tab) },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Icon(tab.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(10.dp))
            Text(count?.toString() ?: "…", style = MaterialTheme.typography.headlineMedium)
            Text(tab.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * Kalender satu minggu (Sen–Min). Hari ini berlingkar biru, titik di bawah tanggal = ada yang masuk hari itu.
 * Panah untuk pindah minggu; ketuk tanggal untuk melihat jumlah yang masuk.
 */
@Composable
private fun WeekCalendar(incomingDates: List<LocalDate>) {
    val today = remember { LocalDate.now() }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val start = today.with(DayOfWeek.MONDAY).plusWeeks(weekOffset.toLong())
    val days = (0L until 7L).map { start.plusDays(it) }
    val perDay = remember(incomingDates) { incomingDates.groupingBy { it }.eachCount() }
    val selectedDate = LocalDate.ofEpochDay(selected)
    val monthTitle = remember(start) {
        start.plusDays(3).format(DateTimeFormatter.ofPattern("MMMM yyyy", ID)).replaceFirstChar { it.uppercase() }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(monthTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = { weekOffset-- }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Minggu sebelumnya")
                }
                IconButton(onClick = { weekOffset++ }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Minggu berikutnya")
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                days.forEach { day ->
                    val isToday = day == today
                    val isSelected = day.toEpochDay() == selected
                    val hasItems = (perDay[day] ?: 0) > 0
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selected = day.toEpochDay() }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, ID).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        val (bg, fg) = when {
                            isToday -> MaterialTheme.colorScheme.primary to Color.White
                            isSelected -> Sky50 to MaterialTheme.colorScheme.primary
                            else -> Color.Transparent to MaterialTheme.colorScheme.onSurface
                        }
                        Box(Modifier.size(34.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                            Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium, color = fg)
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.size(5.dp).clip(CircleShape)
                                .background(if (hasItems) MaterialTheme.colorScheme.primary else Color.Transparent),
                        )
                    }
                }
            }
            Hairline(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            val n = perDay[selectedDate] ?: 0
            val label = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM", ID)).replaceFirstChar { it.uppercase() }
            Text(
                if (n == 0) "$label · tidak ada yang masuk" else "$label · $n masuk dan masih menunggu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}

/** Kartu pengingat yang bisa digeser, dengan titik halaman seperti iklan di Beranda. */
@Composable
private fun TipsCarousel() {
    val pager = rememberPagerState(pageCount = { TIPS.size })
    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = ScreenPadding),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val tip = TIPS[page]
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Sky50)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(tip.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tip.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        tip.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PagerDots(count = TIPS.size, current = pager.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun IncomingRow(item: IncomingItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(item.tab.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (item.at > 0) {
            Text(timeAgo(item.at), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
