package com.aibot.serabutin.feature.taskfeed

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.style.TextAlign
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.Blue30
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.aibot.serabutin.ui.theme.Blue40
import com.aibot.serabutin.ui.theme.Blue60
import com.aibot.serabutin.ui.theme.StatusBarTint
import com.aibot.serabutin.ui.theme.Blue95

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
    val side = Modifier.padding(horizontal = 20.dp)

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- header bergradasi biru pudar ----------
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(StatusBarTint, Blue95, MaterialTheme.colorScheme.background)))
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.clip(CircleShape).clickable(onClick = onOpenProfile)) {
                        Avatar(name = state.me?.displayName ?: "", photoUrl = state.me?.photoUrl, size = 48)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Halo,", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            state.me?.displayName ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 1.dp) {
                        NotificationBell(onClick = onOpenNotifications)
                    }
                }

                SearchRow(
                    query = f.query,
                    onQuery = viewModel::setQuery,
                    categories = viewModel.config.categories,
                    selectedCategory = f.category,
                    onPickCategory = viewModel::toggleCategory,
                    filterActive = state.isFiltering,
                    onReset = viewModel::clearFilter,
                )
            }
        }

        // ---------- banner pasang tugas ----------
        if (!state.isFiltering) item { PostTaskBanner(onPostTask, side) }

        // ---------- kategori (grid 4 kolom) ----------
        item {
            SectionTitle(
                "Kategori",
                if (state.isFiltering) "Reset" else null,
                viewModel::clearFilter,
                side,
            )
        }
        item { CategoryGrid(viewModel.config.categories, f.category, viewModel::toggleCategory, side) }

        // ---------- dompet ----------
        if (!state.isFiltering) item { WalletSummary(state.wallet?.available, state.wallet?.held, onOpenWallet, side) }

        // ---------- toggle jenis ----------
        item {
            Segmented(
                options = listOf("Semua" to null, "Online" to TaskType.ONLINE, "Tatap muka" to TaskType.ONSITE),
                selected = f.type,
                onSelect = viewModel::setType,
                modifier = side,
            )
        }

        // ---------- peluang buat kamu ----------
        if (!state.isFiltering) {
            item { SectionTitle("Peluang buat kamu", modifier = side) }
            if (state.forYou.isNotEmpty()) {
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.forYou, key = { "fy-" + it.id }) { t -> TaskCardCompact(t, onClick = { onOpenTask(t.id) }) }
                    }
                }
            } else if (state.tasks != null) {
                item { EmptyChanceCard(onOpenProfile, side) }
            }
            if (state.me?.skills.isNullOrEmpty()) {
                item {
                    IconText(
                        Icons.Outlined.Lightbulb,
                        "Isi keahlian dan kotamu di Profil supaya rekomendasi makin pas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconTint = Amber40,
                        iconSize = 16,
                        maxLines = 2,
                        modifier = side,
                    )
                }
            }
        }

        // ---------- baru diposting ----------
        item { SectionTitle(if (state.isFiltering) "Hasil (${state.tasks?.size ?: 0})" else "Baru diposting", modifier = side) }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        val tasks = state.tasks
        when {
            tasks == null -> item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            tasks.isEmpty() -> item {
                Text(
                    if (state.isFiltering) "Tidak ada tugas yang cocok. Coba kata lain atau reset filter."
                    else "Belum ada tugas terbuka. Cek lagi nanti, atau pasang tugasmu sendiri lewat tombol + di bawah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side,
                )
            }
            else -> items(tasks, key = { it.id }) { task -> TaskCard(task, onClick = { onOpenTask(task.id) }, modifier = side) }
        }

        // ---------- penggarap teraktif ----------
        if (!state.isFiltering && state.topWorkers.isNotEmpty()) {
            item { TopWorkers(state.topWorkers, side) }
        }

        // ---------- panduan pakai ----------
        if (!state.isFiltering) {
            item { SectionTitle("Panduan pakai", modifier = side) }
            item { GuideRow() }
        }
    }
}

@Composable
private fun SearchRow(
    query: String,
    onQuery: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String?,
    onPickCategory: (String) -> Unit,
    filterActive: Boolean,
    onReset: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Cari tugas, kategori, lokasi") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, contentDescription = "Hapus") }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.weight(1f).height(56.dp),
        )
        Box {
            Surface(
                onClick = { menu = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BadgedBox(badge = { if (filterActive) Badge(containerColor = Amber40) }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Filter", tint = Color.White)
                    }
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                Text(
                    "Filter kategori",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                categories.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c, fontWeight = if (c == selectedCategory) FontWeight.Bold else null) },
                        leadingIcon = { Icon(categoryStyle(c).icon, contentDescription = null, tint = categoryStyle(c).tint) },
                        trailingIcon = { if (c == selectedCategory) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = { onPickCategory(c); menu = false },
                    )
                }
                if (filterActive) {
                    DropdownMenuItem(
                        text = { Text("Reset semua filter", color = MaterialTheme.colorScheme.error) },
                        onClick = { onReset(); menu = false },
                    )
                }
            }
        }
    }
}

/** Grid kategori 4 kolom: kotak putih membulat, ikon garis berwarna, label di bawah. */
@Composable
private fun CategoryGrid(categories: List<String>, selected: String?, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    val st = categoryStyle(c)
                    val isSel = selected == c
                    Surface(
                        onClick = { onPick(c) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) st.tint.copy(alpha = 0.10f) else Color.White,
                        border = BorderStroke(1.dp, if (isSel) st.tint else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).height(92.dp),
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(st.icon, contentDescription = null, tint = st.tint, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                categoryShortName(c),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) st.tint else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isSel) FontWeight.SemiBold else null,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PostTaskBanner(onPostTask: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Blue30, Blue40, Blue60))),
    ) {
        // ikon besar transparan di kanan sebagai ilustrasi
        Icon(
            Icons.Outlined.Handyman,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(130.dp),
        )
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Butuh bantuan?", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
            Text("Pasang tugas, beres cepat.", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(2.dp))
            BannerPoint(Icons.Outlined.Shield, "Dana ditahan aman sampai pekerjaan disetujui")
            BannerPoint(Icons.Outlined.StarOutline, "Pilih penggarap dari rating dan level")
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onPostTask,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Blue40),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pasang tugas")
            }
        }
    }
}

@Composable
private fun BannerPoint(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    IconText(
        icon,
        text,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.9f),
        iconTint = Color.White,
        iconSize = 16,
        maxLines = 2,
    )
}

@Composable
private fun Segmented(
    options: List<Pair<String, TaskType?>>,
    selected: TaskType?,
    onSelect: (TaskType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(4.dp)) {
            options.forEach { (label, type) ->
                val sel = selected == type
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onSelect(type) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (sel) FontWeight.Bold else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action, color = MaterialTheme.colorScheme.primary) }
    }
}

/** Kartu putih ringkas: saldo + tombol Top-up. */
@Composable
private fun WalletSummary(available: Long?, held: Long?, onOpenWallet: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onOpenWallet,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Saldo tersedia", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    available?.let(::formatRupiah) ?: "…",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if ((held ?: 0L) > 0) {
                    Text(
                        "Ditahan: ${formatRupiah(held ?: 0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(onClick = onOpenWallet, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) { Text("Top-up") }
        }
    }
}

@Composable
private fun TopWorkers(users: List<User>, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Penggarap teraktif", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            users.forEachIndexed { i, u ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (i == 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "#${i + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (i == 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Avatar(name = u.displayName, photoUrl = u.photoUrl, size = 40)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                            if (u.level >= 2) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Terverifikasi", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp).size(14.dp))
                            }
                        }
                        Text("${u.tasksCompleted} tugas selesai", style = MaterialTheme.typography.bodySmall)
                    }
                    if (u.ratingCount > 0) {
                        IconText(
                            Icons.Rounded.Star,
                            "%.1f".format(u.ratingSum.toDouble() / u.ratingCount),
                            iconTint = Amber40,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChanceCard(onOpenProfile: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.SearchOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text("Belum ada peluang baru", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Tugas terbuka akan muncul di sini. Sambil menunggu, lengkapi profilmu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onOpenProfile) { Text("Profil") }
        }
    }
}

private data class Guide(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val subtitle: String, val tint: Color, val steps: List<String>)

private val GUIDES = listOf(
    Guide(
        Icons.Outlined.WorkOutline, "Cara dapat tugas", "Buat penggarap", Color(0xFF1652C4),
        listOf(
            "Cari tugas di Beranda, pakai kolom cari atau kategori.",
            "Buka tugasnya, baca detail dan bayaranmu (sudah dipotong biaya 5%).",
            "Tekan Lamar dan tulis pesan singkat ke pemberi tugas.",
            "Kalau kamu dipilih, tugasnya muncul di tab Tugas Saya.",
            "Kerjakan, lalu kirim bukti (foto dan catatan).",
            "Setelah disetujui, bayaran masuk ke Dompet.",
        ),
    ),
    Guide(
        Icons.Outlined.EditNote, "Cara pasang tugas", "Buat pemberi tugas", Color(0xFF7C3AED),
        listOf(
            "Top-up saldo dulu di tab Dompet.",
            "Tekan tombol + di tengah bawah, isi judul, kategori, jenis, dan bayaran.",
            "Saat dipublikasikan, bayaran ditahan aman oleh Serabut.in.",
            "Lihat pelamar, cek profil dan ratingnya, lalu pilih satu.",
            "Cek bukti kerja. Setujui, atau minta revisi kalau belum pas.",
            "Beri rating supaya penggarap lain makin terpercaya.",
        ),
    ),
    Guide(
        Icons.Outlined.Shield, "Bayaran aman", "Cara kerja dana ditahan", Color(0xFF16A34A),
        listOf(
            "Uang pemberi tugas ditahan saat tugas dipublikasikan, bukan langsung ke penggarap.",
            "Penggarap bisa kerja tenang karena uangnya sudah pasti ada.",
            "Uang baru dilepas ke penggarap setelah pekerjaan disetujui.",
            "Kalau tugas dibatalkan sebelum ada penggarap, uang kembali utuh.",
            "Kalau ada masalah, ajukan sengketa dan admin akan memutuskan pembagiannya.",
        ),
    ),
    Guide(
        Icons.Outlined.LocationOn, "Mode Aman", "Untuk tugas tatap muka", Color(0xFFE08A00),
        listOf(
            "Untuk tugas tatap muka, buka Mode Aman sebelum berangkat.",
            "Check-in saat sudah sampai di lokasi (harus dekat titik tugas).",
            "Timer berjalan dan pemberi tugas bisa melihat statusmu.",
            "Ada tombol darurat untuk menelepon atau SMS kontak daruratmu.",
            "Bukti kerja tatap muka baru bisa dikirim setelah check-in.",
        ),
    ),
    Guide(
        Icons.Outlined.VerifiedUser, "Naik level", "Verifikasi identitas", Color(0xFF0E7490),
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
private fun GuideRow() {
    var open by remember { mutableStateOf<Guide?>(null) }
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(GUIDES, key = { it.title }) { g ->
            Card(
                onClick = { open = g },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.width(160.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = g.tint.copy(alpha = 0.12f), modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(g.icon, contentDescription = null, tint = g.tint) }
                    }
                    Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        g.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("Baca selengkapnya", style = MaterialTheme.typography.labelMedium, color = g.tint, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    val g = open
    if (g != null) {
        AlertDialog(
            onDismissRequest = { open = null },
            confirmButton = { TextButton(onClick = { open = null }) { Text("Mengerti") } },
            icon = { Icon(g.icon, contentDescription = null, tint = g.tint, modifier = Modifier.size(32.dp)) },
            title = { Text(g.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    g.steps.forEachIndexed { i, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = CircleShape, color = g.tint, modifier = Modifier.size(22.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${i + 1}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            containerColor = Color.White,
        )
    }
}
