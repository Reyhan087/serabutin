package com.aibot.serabutin.feature.taskfeed

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.RectangleShape
import com.aibot.serabutin.ui.theme.Sky50
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.aibot.serabutin.R
import com.aibot.serabutin.core.designsystem.BackdropStyle
import com.aibot.serabutin.core.designsystem.UseBackdrop
import com.aibot.serabutin.ui.theme.Sky100
import com.aibot.serabutin.ui.theme.Sky200
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.ListRow
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SectionHeader
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.core.designsystem.TaskCardCompact
import com.aibot.serabutin.core.designsystem.categoryShortName
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.feature.notifications.NotificationBell
import com.aibot.serabutin.feature.profile.Avatar
import com.aibot.serabutin.ui.theme.Amber40
import java.util.Calendar

/**
 * Beranda. Susunan: sapaan ringkas → cari → saldo → ajakan pasang tugas → kategori →
 * peluang buat kamu → tugas terbuka → penggarap teraktif → panduan pakai.
 * Pemisah antarbagian memakai jarak dan garis tipis, bukan kartu di setiap bagian.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskFeedScreen(
    onOpenTask: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
    onPostTask: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: TaskFeedViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val f = state.filter
    val side = Modifier.padding(horizontal = ScreenPadding)

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var openGuide by remember { mutableStateOf<Guide?>(null) }

    UseBackdrop(BackdropStyle.Home)

    // Kolom cari dianggap "menempel" begitu sapaan (item 0) sudah tergulir keluar.
    val searchPinned by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    // Posisi judul "Tugas terbuka" di daftar, untuk tombol "Cari tugas" di carousel.
    // Harus mengikuti urutan item di bawah (hanya dipakai saat tidak sedang memfilter).
    val tasksHeaderIndex = 6 + 1 +
        (if (state.forYou.isNotEmpty() || state.tasks != null) 1 else 0) +
        (if (state.me?.skills.isNullOrEmpty()) 1 else 0)

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // ---------- sapaan ----------
        item {
            TopBar(
                name = state.me?.displayName.orEmpty(),
                photoUrl = state.me?.photoUrl,
                onOpenProfile = onOpenProfile,
                onOpenNotifications = onOpenNotifications,
            )
        }

        // ---------- cari (sticky) ----------
        // stickyHeader: sapaan di atasnya ikut tergulir hilang, kolom cari menempel di atas daftar.
        // Saat menempel, latarnya jadi solid biru lembut (sama dengan status bar) + bayangan tipis.
        stickyHeader(key = "search") {
            val bg by animateColorAsState(if (searchPinned) Sky50 else Color.Transparent, label = "searchBg")
            val elevation by animateDpAsState(if (searchPinned) 3.dp else 0.dp, label = "searchElevation")
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(elevation, RectangleShape, clip = false, ambientColor = Sky200, spotColor = Sky200)
                    .background(bg)
                    .padding(horizontal = ScreenPadding, vertical = 8.dp),
            ) {
                SearchField(
                    query = f.query,
                    onQuery = viewModel::setQuery,
                    type = f.type,
                    onType = viewModel::setType,
                    filterActive = state.isFiltering,
                    onReset = viewModel::clearFilter,
                )
            }
        }

        if (!state.isFiltering) {
            // ---------- saldo ----------
            item {
                BalanceStrip(
                    available = state.wallet?.available,
                    held = state.wallet?.held ?: 0L,
                    onOpenWallet = onOpenWallet,
                    modifier = side.padding(top = 4.dp),
                )
            }
            // ---------- carousel promosi ----------
            item {
                PromoCarousel(
                    onPostTask = onPostTask,
                    onFindTasks = { scope.launch { listState.animateScrollToItem(tasksHeaderIndex - 1) /* -1: judul tidak tertutup kolom cari yang menempel */ } },
                    onLearnMore = { openGuide = GUIDES.first { it.title == "Bayaran aman" } },
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }

        // ---------- kategori ----------
        item {
            SectionHeader(
                "Kategori",
                side.padding(top = 24.dp),
                accent = true,
                action = if (f.category != null) "Reset" else null,
                onAction = { f.category?.let(viewModel::toggleCategory) },
            )
        }
        item { CategoryGrid(viewModel.config.categories, f.category, viewModel::toggleCategory, side.padding(top = 4.dp)) }

        // ---------- peluang buat kamu ----------
        if (!state.isFiltering) {
            item { SectionHeader("Peluang buat kamu", side.padding(top = 24.dp), accent = true) }
            if (state.forYou.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // vertical padding di atas memberi ruang untuk bayangan tipis kartu
                        items(state.forYou, key = { "fy-" + it.id }) { t -> TaskCardCompact(t, onClick = { onOpenTask(t.id) }) }
                    }
                }
            } else if (state.tasks != null) {
                item {
                    Text(
                        "Belum ada peluang baru. Tugas terbuka akan muncul di sini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = side.padding(vertical = 4.dp),
                    )
                }
            }
            if (state.me?.skills.isNullOrEmpty()) {
                item {
                    Text(
                        "Isi keahlian dan kotamu di Profil agar rekomendasi lebih tepat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = side
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenProfile),
                    )
                }
            }
        }

        // ---------- tugas terbuka ----------
        item {
            SectionHeader(
                if (state.isFiltering) "Hasil pencarian (${state.tasks?.size ?: 0})" else "Tugas terbuka",
                side.padding(top = 24.dp),
                action = if (state.isFiltering) "Reset" else null,
                onAction = viewModel::clearFilter,
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        val tasks = state.tasks
        when {
            tasks == null -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            tasks.isEmpty() -> item {
                Text(
                    if (state.isFiltering) "Tidak ada tugas yang cocok. Coba kata lain atau reset filter."
                    else "Belum ada tugas terbuka. Cek lagi nanti, atau pasang tugasmu sendiri.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 4.dp),
                )
            }
            else -> {
                item { Hairline(side) }
                items(tasks, key = { it.id }) { task ->
                    TaskCard(task, onClick = { onOpenTask(task.id) }, showDivider = task.id != tasks.last().id)
                }
                item { Hairline(side) }
            }
        }

        if (!state.isFiltering) {
            // ---------- penggarap teraktif ----------
            if (state.topWorkers.isNotEmpty()) {
                item { SectionHeader("Penggarap teraktif", side.padding(top = 24.dp)) }
                items(state.topWorkers.size) { i ->
                    WorkerRow(i + 1, state.topWorkers[i], showDivider = i < state.topWorkers.lastIndex)
                }
            }

            // ---------- panduan pakai ----------
            item { SectionHeader("Panduan pakai", side.padding(top = 24.dp)) }
            item { GuideList(onOpen = { openGuide = it }) }
        }
    }

    openGuide?.let { g -> GuideDialog(g, onDismiss = { openGuide = null }) }
}

// ================================================================ bagian atas

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

@Composable
private fun TopBar(name: String, photoUrl: String?, onOpenProfile: () -> Unit, onOpenNotifications: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = ScreenPadding, end = ScreenPadding - 12.dp, top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenProfile),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // cincin putih tipis agar avatar terpisah dari latar biru
            Box(
                Modifier
                    .size(44.dp)
                    .shadow(2.dp, CircleShape, ambientColor = Sky200, spotColor = Sky200)
                    .background(Color.White, CircleShape)
                    .padding(2.dp),
            ) { Avatar(name = name, photoUrl = photoUrl, size = 40) }
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        NotificationBell(onClick = onOpenNotifications)
    }
}

/** Kolom cari 44dp berisi abu lembut; ikon filter ada di dalam kolom, bukan tombol terpisah. */
@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    type: TaskType?,
    onType: (TaskType?) -> Unit,
    filterActive: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .shadow(2.dp, CircleShape, ambientColor = Sky200, spotColor = Sky200)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Sky100, CircleShape)
            .padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("Cari tugas, kategori, atau lokasi", style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Hapus", tint = muted, modifier = Modifier.size(18.dp))
            }
        }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(44.dp)) {
                BadgedBox(badge = { if (type != null) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                    Icon(
                        Icons.Outlined.Tune,
                        contentDescription = "Filter",
                        tint = if (type != null) MaterialTheme.colorScheme.primary else muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                Text(
                    "Jenis tugas",
                    style = MaterialTheme.typography.labelMedium,
                    color = muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                listOf<Pair<String, TaskType?>>("Semua" to null, "Online" to TaskType.ONLINE, "Tatap muka" to TaskType.ONSITE).forEach { (label, t) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = { if (type == t) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = { onType(t); menu = false },
                    )
                }
                if (filterActive) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DropdownMenuItem(text = { Text("Reset semua filter") }, onClick = { onReset(); menu = false })
                }
            }
        }
    }
}

/** Saldo menyatu dengan layout: satu baris, tanpa kartu besar. */
@Composable
private fun BalanceStrip(available: Long?, held: Long, onOpenWallet: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenWallet)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Saldo tersedia", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(available?.let(::formatRupiah) ?: "—", style = MaterialTheme.typography.titleLarge)
        }
        if (held > 0) {
            Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.End) {
                Text("Ditahan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatRupiah(held), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Isi saldo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ================================================================ kategori

/** Grid 4 kolom: wadah ikon seragam 52dp + label satu baris. Satu warna aksen untuk semua kategori. */
@Composable
private fun CategoryGrid(categories: List<String>, selected: String?, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    val isSel = selected == c
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPick(c) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IconWell(categoryStyle(c).icon, size = 56.dp, selected = isSel, soft = true, radius = 22.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            categoryShortName(c),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ================================================================ penggarap teraktif

@Composable
private fun WorkerRow(rank: Int, u: User, showDivider: Boolean) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "$rank",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(16.dp),
            )
            Avatar(name = u.displayName, photoUrl = u.photoUrl, size = 36)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (u.level >= 2) {
                        Icon(
                            Icons.Outlined.Verified,
                            contentDescription = "Terverifikasi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp).size(14.dp),
                        )
                    }
                }
                Text("${u.tasksCompleted} tugas selesai", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (u.ratingCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Amber40, modifier = Modifier.size(14.dp))
                    Text("%.1f".format(u.ratingSum.toDouble() / u.ratingCount), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (showDivider) Hairline(Modifier.padding(end = ScreenPadding), inset = ScreenPadding + 76.dp)
    }
}

// ================================================================ panduan pakai

internal data class Guide(val icon: ImageVector, val title: String, val subtitle: String, val steps: List<String>)

internal val GUIDES = listOf(
    Guide(
        Icons.Outlined.WorkOutline, "Cara dapat tugas", "Untuk penggarap",
        listOf(
            "Cari tugas di Beranda, pakai kolom cari atau kategori.",
            "Buka tugasnya, baca detail dan bayaranmu (sudah dipotong biaya 5%).",
            "Tekan Lamar dan tulis pesan singkat ke pemberi tugas.",
            "Kalau kamu dipilih, tugasnya muncul di tab Tugas.",
            "Kerjakan, lalu kirim bukti (foto dan catatan).",
            "Setelah disetujui, bayaran masuk ke Dompet.",
        ),
    ),
    Guide(
        Icons.Outlined.EditNote, "Cara pasang tugas", "Untuk pemberi tugas",
        listOf(
            "Isi saldo dulu di tab Dompet.",
            "Tekan Pasang di tengah bawah, lalu isi judul, kategori, jenis, dan bayaran.",
            "Saat diterbitkan, bayaran ditahan aman oleh Serabut.in.",
            "Lihat pelamar, cek profil dan ratingnya, lalu pilih satu.",
            "Cek bukti kerja. Setujui, atau minta revisi kalau belum pas.",
            "Beri rating supaya penggarap lain makin terpercaya.",
        ),
    ),
    Guide(
        Icons.Outlined.Shield, "Bayaran aman", "Cara kerja dana ditahan",
        listOf(
            "Uang pemberi tugas ditahan saat tugas diterbitkan, bukan langsung ke penggarap.",
            "Penggarap bisa kerja tenang karena uangnya sudah pasti ada.",
            "Uang baru dilepas ke penggarap setelah pekerjaan disetujui.",
            "Kalau tugas dibatalkan sebelum ada penggarap, uang kembali utuh.",
            "Kalau ada masalah, ajukan sengketa dan admin akan memutuskan pembagiannya.",
        ),
    ),
    Guide(
        Icons.Outlined.LocationOn, "Mode Aman", "Untuk tugas tatap muka",
        listOf(
            "Untuk tugas tatap muka, buka Mode Aman sebelum berangkat.",
            "Check-in saat sudah sampai di lokasi (harus dekat titik tugas).",
            "Timer berjalan dan pemberi tugas bisa melihat statusmu.",
            "Ada tombol darurat untuk menelepon atau SMS kontak daruratmu.",
            "Bukti kerja tatap muka baru bisa dikirim setelah check-in.",
        ),
    ),
    Guide(
        Icons.Outlined.VerifiedUser, "Naik level", "Verifikasi identitas",
        listOf(
            "Semua akun mulai dari Level 1 dan hanya bisa tugas Online.",
            "Buka Profil, lalu Verifikasi, dan unggah foto KTP serta selfie.",
            "Setelah admin menyetujui, akunmu naik ke Level 2 dan dapat tanda terverifikasi.",
            "Level 2 bisa memasang dan melamar tugas tatap muka.",
            "Level 3 otomatis setelah 5 tugas selesai dengan rating minimal 4,5.",
        ),
    ),
)

@Composable
private fun GuideList(onOpen: (Guide) -> Unit) {
    Column {
        GUIDES.forEachIndexed { i, g ->
            ListRow(g.icon, g.title, onClick = { onOpen(g) }, subtitle = g.subtitle)
            if (i < GUIDES.lastIndex) Hairline(Modifier.padding(end = ScreenPadding), inset = ScreenPadding + 50.dp)
        }
    }
}

@Composable
private fun GuideDialog(g: Guide, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Mengerti") } },
        icon = { Icon(g.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(g.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                g.steps.forEachIndexed { i, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            modifier = Modifier.size(22.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${i + 1}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
    )
}
