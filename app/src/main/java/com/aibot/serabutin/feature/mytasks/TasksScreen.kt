package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.ActiveFilterChips
import com.aibot.serabutin.core.designsystem.BrowseCard
import com.aibot.serabutin.core.designsystem.categoryStyle
import androidx.compose.ui.graphics.vector.ImageVector
import com.aibot.serabutin.core.designsystem.CategoryTabs
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SearchBar
import com.aibot.serabutin.core.designsystem.SegmentedTabs
import com.aibot.serabutin.core.designsystem.SortFilterRow
import com.aibot.serabutin.core.designsystem.SortSheet
import com.aibot.serabutin.core.util.formatRupiahShort
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.feature.services.ServiceBrowse
import com.aibot.serabutin.feature.services.ServiceListViewModel
import com.aibot.serabutin.feature.taskfeed.BrowseSort
import com.aibot.serabutin.feature.taskfeed.FilterSheet
import com.aibot.serabutin.feature.taskfeed.TaskFeedViewModel

/** Permintaan dari luar untuk membuka tab Cari (mis. dari kategori Beranda: buka Filter dengan kategori terpilih). */
data class TasksRequest(
    val category: String? = null,
    val segment: Int = 0,        // 0 = Tugas, 1 = Jasa
    val openFilter: Boolean = false,
    val allCategories: Boolean = false,   // "Lihat semua" di Beranda: buka tab kategori Semua
    val id: Long = System.nanoTime(),
)

/** Urutan yang bisa dipilih per segmen. */
private val TASK_SORTS = listOf(BrowseSort.NEWEST, BrowseSort.PRICE_HIGH, BrowseSort.PRICE_LOW, BrowseSort.SOONEST)
private val SERVICE_SORTS = listOf(BrowseSort.NEWEST, BrowseSort.PRICE_LOW, BrowseSort.PRICE_HIGH)

/**
 * Tab Cari: kolom cari di atas, toggle Tugas | Jasa, tab kategori, tombol Urutkan + Filter, lalu daftar kartu.
 * Tugas milik pengguna sendiri ada di tab Aktivitas.
 */
@Composable
fun TasksScreen(
    request: TasksRequest?,
    onRequestHandled: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenService: (String) -> Unit,
    feed: TaskFeedViewModel = viewModel(),
    services: ServiceListViewModel = viewModel(),
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }   // 0 = Tugas, 1 = Jasa
    var showFilter by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var sheetCategory by remember { mutableStateOf<String?>(null) }
    val state by feed.state.collectAsState()
    val sv by services.state.collectAsState()
    val f = state.filter

    // Dibuka dari kategori Beranda: langsung buka Filter dengan kategori terpilih.
    LaunchedEffect(request?.id) {
        val r = request ?: return@LaunchedEffect
        segment = r.segment
        if (r.allCategories) {
            feed.selectTab(null)
            feed.applyFilter(null, feed.state.value.filter.type)
        }
        // Dari kategori Beranda: kategori langsung diterapkan sebagai filter (tombol Filter menyala + chip).
        if (r.category != null) {
            if (r.segment == 0) feed.applyFilter(r.category, feed.state.value.filter.type)
            else services.applyFilter(r.category, services.state.value.type)
        }
        if (r.openFilter) {
            sheetCategory = r.category
            showFilter = true
        }
        onRequestHandled()
    }

    Column(Modifier.fillMaxSize()) {
        SearchBar(
            query = if (segment == 0) f.query else sv.query,
            onQuery = { if (segment == 0) feed.setQuery(it) else services.setQuery(it) },
            modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 16.dp),
            placeholder = if (segment == 0) "Cari tugas, keahlian, atau kota" else "Cari jasa, keahlian, atau kota",
        )
        SegmentedTabs(
            options = listOf("Cari tugas" to Icons.Outlined.WorkOutline, "Cari jasa" to Icons.Outlined.Storefront),
            selected = segment,
            onSelect = { segment = it },
            modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 14.dp),
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f)) {
            if (segment == 1) {
                ServiceBrowse(
                    onOpenService = onOpenService,
                    onOpenSort = { showSort = true },
                    onOpenFilter = { sheetCategory = if (sv.categoryFromFilter) sv.category else null; showFilter = true },
                    vm = services,
                )
            } else {
                BrowseTasks(
                    feed = feed,
                    onOpenTask = onOpenTask,
                    onOpenSort = { showSort = true },
                    onOpenFilter = { sheetCategory = if (f.categoryFromFilter) f.category else null; showFilter = true },
                )
            }
        }
    }

    if (showFilter) {
        if (segment == 0) {
            FilterSheet(
                categories = feed.config.categories,
                category = sheetCategory,
                type = f.type,
                onApply = { c, t -> feed.applyFilter(c, t); showFilter = false },
                onDismiss = { showFilter = false },
            )
        } else {
            FilterSheet(
                categories = services.config.categories,
                category = sheetCategory,
                type = sv.type,
                onApply = { c, t -> services.applyFilter(c, t); showFilter = false },
                onDismiss = { showFilter = false },
                title = "Filter jasa",
                typeLabel = "Jenis jasa",
            )
        }
    }
    if (showSort) {
        val sorts = if (segment == 0) TASK_SORTS else SERVICE_SORTS
        val current = if (segment == 0) f.sort else sv.sort
        SortSheet(
            options = sorts.map { if (segment == 0) it.taskLabel else it.serviceLabel },
            selected = sorts.indexOf(current).coerceAtLeast(0),
            onSelect = { i ->
                if (segment == 0) feed.setSort(sorts[i]) else services.setSort(sorts[i])
                showSort = false
            },
            onDismiss = { showSort = false },
        )
    }
}

@Composable
private fun BrowseTasks(feed: TaskFeedViewModel, onOpenTask: (String) -> Unit, onOpenSort: () -> Unit, onOpenFilter: () -> Unit) {
    val state by feed.state.collectAsState()
    val f = state.filter
    val side = Modifier.padding(horizontal = ScreenPadding)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CategoryTabs(feed.config.categories, f.category, feed::selectTab, highlight = !f.categoryFromFilter) }
        item { SortFilterRow(if (f.sort == BrowseSort.NEWEST) "Urutkan" else f.sort.taskLabel, onOpenSort, f.filterCount, onOpenFilter) }
        if (f.filterCount > 0) {
            item {
                ActiveFilterChips(
                    activeChips(
                        category = f.category.takeIf { f.categoryFromFilter },
                        type = f.type,
                        onClearCategory = { feed.applyFilter(null, f.type) },
                        onClearType = { feed.applyFilter(f.category.takeIf { f.categoryFromFilter }, null) },
                    ),
                )
            }
        }
        item {
            Text(
                "${state.tasks?.size ?: 0} tugas terbuka",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = side,
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        val tasks = state.tasks
        when {
            tasks == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            tasks.isEmpty() -> item {
                Text(
                    if (state.isFiltering) "Tidak ada tugas yang cocok. Coba kata lain atau ubah filter." else "Belum ada tugas terbuka.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 4.dp),
                )
            }
            else -> items(tasks, key = { it.id }) { task -> TaskBrowseCard(task) { onOpenTask(task.id) } }
        }
    }
}

@Composable
private fun TaskBrowseCard(task: Task, onClick: () -> Unit) {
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
        onClick = onClick,
    )
}

/** Chip filter aktif: kategori dari Filter/Beranda (dengan ikonnya) dan jenis Online/Tatap muka. */
internal fun activeChips(
    category: String?,
    type: TaskType?,
    onClearCategory: () -> Unit,
    onClearType: () -> Unit,
): List<Triple<String, ImageVector?, () -> Unit>> = buildList {
    if (category != null) add(Triple(category, categoryStyle(category).icon, onClearCategory))
    if (type != null) add(Triple(if (type == TaskType.ONLINE) "Online" else "Tatap muka", null, onClearType))
}
