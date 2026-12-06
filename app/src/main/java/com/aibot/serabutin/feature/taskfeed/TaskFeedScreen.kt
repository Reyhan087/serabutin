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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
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
import com.aibot.serabutin.core.designsystem.SearchBar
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
import android.app.Activity
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.aibot.serabutin.ui.theme.Background
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import com.aibot.serabutin.core.designsystem.BrowseCard
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.util.formatRupiahShort
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.Task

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
    onOpenCategory: (String) -> Unit,
    onSeeAllCategories: () -> Unit = {},
    onOpenBrowse: (segment: Int) -> Unit = {},
    onOpenService: (String) -> Unit = {},
    viewModel: TaskFeedViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val f = state.filter
    val side = Modifier.padding(horizontal = ScreenPadding)

    val listState = rememberLazyListState()
    var openGuide by remember { mutableStateOf<Guide?>(null) }

    UseBackdrop(BackdropStyle.HomeBrand)
    // Status bar biru: ikon jam/baterai jadi putih selama Beranda tampil.
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose { controller?.isAppearanceLightStatusBars = true }
    }

    // Kolom cari dianggap "menempel" begitu sapaan (item 0) sudah tergulir keluar.
    val searchPinned by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // ---------- header biru: sapaan, notifikasi, profil, saldo ----------
        item {
            HomeHeader(
                name = state.me?.displayName.orEmpty(),
                photoUrl = state.me?.photoUrl,
                available = state.wallet?.available,
                held = state.wallet?.held ?: 0L,
                onOpenProfile = onOpenProfile,
                onOpenNotifications = onOpenNotifications,
                onOpenWallet = onOpenWallet,
            )
        }

        // ---------- cari (sticky) ----------
        // stickyHeader: sapaan di atasnya ikut tergulir hilang, kolom cari menempel di atas daftar.
        // Saat menempel, latarnya jadi solid biru lembut (sama dengan status bar) + bayangan tipis.
        stickyHeader(key = "search") {
            val bg by animateColorAsState(if (searchPinned) Background else Color.Transparent, label = "searchBg")
            val elevation by animateDpAsState(if (searchPinned) 3.dp else 0.dp, label = "searchElevation")
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(elevation, RectangleShape, clip = false, ambientColor = Sky200, spotColor = Sky200)
                    .background(bg)
                    .padding(horizontal = ScreenPadding, vertical = 8.dp),
            ) {
                SearchBar(f.query, viewModel::setQuery)
            }
        }

        if (!state.isFiltering) {
            // ---------- carousel promosi ----------
            item {
                PromoCarousel(
                    onPostTask = onPostTask,
                    onFindTasks = { onOpenBrowse(0) },
                    onLearnMore = { openGuide = GUIDES.first { it.title == "Bayaran aman" } },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        // ---------- kategori: satu baris, digeser atau pakai tombol panah ----------
        item {
            CategoryRow(
                categories = viewModel.config.categories,
                onPick = onOpenCategory,
                onSeeAll = onSeeAllCategories,
                modifier = Modifier.padding(top = 24.dp),
            )
        }

        // ---------- peluang buat kamu ----------
        if (!state.isFiltering) {
            item { ArrowHeader("Peluang buat kamu", side.padding(top = 24.dp)) { onOpenBrowse(0) } }
            if (state.forYou.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // vertical padding di atas memberi ruang untuk bayangan tipis kartu
                        items(state.forYou, key = { "fy-" + it.id }) { t -> HomeTaskCard(t, onClick = { onOpenTask(t.id) }) }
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

        // ---------- jasa pilihan ----------
        if (!state.isFiltering) {
            item { ArrowHeader("Jasa pilihan", side.padding(top = 24.dp)) { onOpenBrowse(1) } }
        }
        if (!state.isFiltering && state.services.isEmpty()) {
            item {
                Text(
                    "Belum ada jasa dari pengguna lain. Jasa milikmu sendiri tidak tampil di sini, cek di Aktivitas > Jasa saya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 8.dp),
                )
            }
        }
        if (!state.isFiltering && state.services.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.services, key = { "sv-" + it.id }) { sv -> HomeServiceCard(sv, onClick = { onOpenService(sv.id) }) }
                }
            }
        }

        // ---------- baru diposting (atau hasil pencarian) ----------
        item {
            if (state.isFiltering) {
                SectionHeader(
                    "Hasil pencarian (${state.tasks?.size ?: 0})",
                    side.padding(top = 24.dp),
                    action = "Reset",
                    onAction = viewModel::clearFilter,
                )
            } else {
                ArrowHeader("Baru diposting", side.padding(top = 24.dp)) { onOpenBrowse(0) }
            }
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        val tasks = state.tasks?.let { list -> if (state.isFiltering) list else list.sortedByDescending { it.createdAt }.take(5) }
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
            else -> items(tasks, key = { it.id }) { task ->
                BrowseCard(
                    category = task.category,
                    title = task.title,
                    price = formatRupiahShort(task.pay),
                    priceSuffix = null,
                    badge = "Terbuka",
                    place = if (task.type == TaskType.ONLINE) "Online" else task.address?.takeIf { it.isNotBlank() } ?: "Tatap muka",
                    time = timeAgo(task.createdAt),
                    owner = task.posterName,
                    verified = task.posterLevel >= 2,
                    onClick = { onOpenTask(task.id) },
                    modifier = Modifier.padding(top = 12.dp),
                )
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

/**
 * Header biru Beranda: sapaan + nama di kiri, tombol notifikasi dan profil (kotak putih membulat) di kanan,
 * lalu kartu saldo tembus pandang. Bagian bawahnya melengkung putih seperti lembaran yang naik ke atas.
 */
@Composable
private fun HomeHeader(
    name: String,
    photoUrl: String?,
    available: Long?,
    held: Long,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().background(primary)) {
        Column(Modifier.fillMaxWidth().padding(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 44.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    Text(
                        name.ifBlank { "Halo" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HeaderSquare { NotificationBell(onClick = onOpenNotifications, tint = primary) }
                Spacer(Modifier.width(10.dp))
                // Tombol Profil: foto/inisial pengguna
                HeaderSquare(onClick = onOpenProfile, label = "Buka profil") { Avatar(name = name, photoUrl = photoUrl, size = 34) }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenWallet)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Saldo tersedia", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    Text(available?.let(::formatRupiah) ?: "—", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (held > 0) {
                        Text("Ditahan ${formatRupiah(held)}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
                Row(
                    Modifier.clip(CircleShape).background(Color.White).padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Isi saldo", style = MaterialTheme.typography.labelMedium, color = primary)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        // Lengkung lembaran di bawah header (warna latar halaman)
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(24.dp)
                .background(Background, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        )
    }
}

/** Kotak putih membulat 44dp untuk tombol di header biru. */
@Composable
private fun HeaderSquare(onClick: (() -> Unit)? = null, label: String? = null, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick, onClickLabel = label) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// ================================================================ kartu horizontal

/** Judul bagian + tombol panah bulat di kanan (membuka daftar lengkap di tab Cari). */
@Composable
private fun ArrowHeader(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Lihat semua $title", modifier = Modifier.size(20.dp))
            }
        }
    }
}

private val HOME_CARD_WIDTH = 250.dp

/** Kartu tugas di "Peluang buat kamu": pita atas berwarna (kategori + Terbuka), lalu judul dan info. */
@Composable
private fun HomeTaskCard(task: Task, onClick: () -> Unit) {
    val style = categoryStyle(task.category)
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .width(HOME_CARD_WIDTH)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().background(style.tint.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallPill(categoryShortName(task.category), style.tint, filled = true)
            SmallPill("Terbuka", MaterialTheme.colorScheme.primary, filled = false)
        }
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatRupiahShort(task.pay), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            CardMeta(Icons.Outlined.LocationOn, if (task.type == TaskType.ONLINE) "Online" else task.address?.takeIf { it.isNotBlank() } ?: "Tatap muka")
            CardMeta(Icons.Outlined.Schedule, timeAgo(task.createdAt))
            CardMeta(Icons.Outlined.PersonOutline, task.posterName)
            if (task.posterLevel >= 2) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Terverifikasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** Kartu jasa di "Jasa pilihan": sampul (foto portofolio pertama atau ikon kategori), lalu judul dan info. */
@Composable
private fun HomeServiceCard(service: Service, onClick: () -> Unit) {
    val style = categoryStyle(service.category)
    val shape = RoundedCornerShape(20.dp)
    val cheapest = service.activePackages.minByOrNull { it.price }
    Column(
        Modifier
            .width(HOME_CARD_WIDTH)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(130.dp).background(style.tint.copy(alpha = 0.10f))) {
            val cover = service.photoUrls.firstOrNull()
            if (cover != null) {
                RemoteImage(cover, Modifier.fillMaxSize())
            } else {
                Box(Modifier.align(Alignment.Center).size(64.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(style.icon, contentDescription = null, tint = style.tint, modifier = Modifier.size(32.dp))
                }
            }
            SmallPill(
                "Jasa ${categoryShortName(service.category)}",
                MaterialTheme.colorScheme.primary,
                filled = true,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                solid = true,
            )
        }
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                service.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Mulai ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatRupiahShort(service.priceFrom), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            cheapest?.estimate?.takeIf { it.isNotBlank() }?.let { CardMeta(Icons.Outlined.Schedule, it) }
            CardMeta(Icons.Outlined.LocationOn, if (service.type == TaskType.ONLINE) "Online" else service.area.ifBlank { "Tatap muka" })
            CardMeta(Icons.Outlined.PersonOutline, service.ownerName)
        }
    }
}

/** Label kecil berbentuk kapsul. solid = latar putih (di atas foto). */
@Composable
private fun SmallPill(text: String, color: Color, filled: Boolean, modifier: Modifier = Modifier, solid: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(if (solid) Color.White else if (filled) Color.White.copy(alpha = 0.7f) else Color.Transparent)
            .border(1.dp, if (filled && !solid) Color.Transparent else color, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun CardMeta(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ================================================================ kategori

/**
 * Kategori satu baris: judul + tombol panah kiri/kanan (kanan terisi biru), lalu kartu putih kecil
 * berisi ikon dan nama. Kartu terakhir "Semua" membuka tab Cari di kategori Semua.
 */
@Composable
private fun CategoryRow(categories: List<String>, onPick: (String) -> Unit, onSeeAll: () -> Unit, modifier: Modifier = Modifier) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 280.dp.toPx() }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), verticalAlignment = Alignment.CenterVertically) {
            Text("Kategori", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            ArrowButton(Icons.AutoMirrored.Outlined.ArrowBack, "Geser kategori ke kiri", filled = false, enabled = rowState.canScrollBackward) {
                scope.launch { rowState.animateScrollBy(-step) }
            }
            Spacer(Modifier.width(8.dp))
            ArrowButton(Icons.AutoMirrored.Outlined.ArrowForward, "Geser kategori ke kanan", filled = true, enabled = rowState.canScrollForward) {
                scope.launch { rowState.animateScrollBy(step) }
            }
        }
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(categories, key = { it }) { c ->
                CategoryTileCard(categoryShortName(c), categoryStyle(c).icon, categoryStyle(c).tint) { onPick(c) }
            }
            item(key = "__all") {
                CategoryTileCard("Semua", Icons.Outlined.GridView, MaterialTheme.colorScheme.primary, onClick = onSeeAll)
            }
        }
    }
}

@Composable
private fun ArrowButton(icon: ImageVector, label: String, filled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (filled) primary.copy(alpha = if (enabled) 1f else 0.35f) else Color.White,
        border = if (filled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (filled) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Kartu kategori putih 84x92: ikon berwarna kategori di atas, nama di bawah. */
@Composable
private fun CategoryTileCard(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .size(width = 84.dp, height = 92.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(40.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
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
            "Kalau kamu dipilih, tugasnya muncul di tab Aktivitas.",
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
