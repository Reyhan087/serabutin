package com.aibot.serabutin.feature.mytasks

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SearchBar
import com.aibot.serabutin.core.designsystem.SegmentedTabs
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.core.designsystem.categoryShortName
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.feature.taskfeed.FilterSheet
import com.aibot.serabutin.feature.taskfeed.TaskFeedViewModel

/** Permintaan dari luar untuk membuka halaman Tugas di segmen tertentu (mis. dari kategori Beranda). */
data class TasksRequest(
    val segment: Int,
    val category: String? = null,
    val openFilter: Boolean = false,
    val id: Long = System.nanoTime(),
)

const val SEGMENT_BROWSE = 0
const val SEGMENT_MINE = 1

/**
 * Halaman Tugas: dua segmen.
 * - "Cari tugas": kolom cari, tab kategori, tombol Filter (bottom sheet), chip filter aktif, daftar tugas terbuka.
 * - "Tugas saya": tugas yang saya pasang & yang saya kerjakan (isi lama halaman ini, tidak diubah).
 */
@Composable
fun TasksScreen(
    request: TasksRequest?,
    onRequestHandled: () -> Unit,
    onPostTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    feed: TaskFeedViewModel = viewModel(),
) {
    var segment by rememberSaveable { mutableIntStateOf(SEGMENT_BROWSE) }
    var showFilter by remember { mutableStateOf(false) }
    var sheetCategory by remember { mutableStateOf<String?>(null) }
    val state by feed.state.collectAsState()
    val f = state.filter

    // Dibuka dari luar: pindah segmen; dari kategori Beranda sekaligus buka Filter dengan kategori terpilih.
    LaunchedEffect(request?.id) {
        val r = request ?: return@LaunchedEffect
        segment = r.segment
        if (r.openFilter) {
            sheetCategory = r.category
            showFilter = true
        }
        onRequestHandled()
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader("Tugas") {
            TextButton(onClick = onPostTask) { IconLabel(Icons.Outlined.Add, "Pasang tugas") }
        }
        SegmentedTabs(
            options = listOf("Cari tugas" to Icons.Outlined.Search, "Tugas saya" to Icons.Outlined.WorkOutline),
            selected = segment,
            onSelect = { segment = it },
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )
        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f)) {
            if (segment == SEGMENT_MINE) {
                MyTasksContent(onOpenApplicants = onOpenApplicants, onOpenProgress = onOpenProgress)
            } else {
                BrowseTasks(
                    feed = feed,
                    onOpenTask = onOpenTask,
                    onOpenFilter = { sheetCategory = f.category; showFilter = true },
                )
            }
        }
    }

    if (showFilter) {
        FilterSheet(
            categories = feed.config.categories,
            category = sheetCategory,
            type = f.type,
            onApply = { c, t -> feed.applyFilter(c, t); showFilter = false },
            onDismiss = { showFilter = false },
        )
    }
}

@Composable
private fun BrowseTasks(feed: TaskFeedViewModel, onOpenTask: (String) -> Unit, onOpenFilter: () -> Unit) {
    val state by feed.state.collectAsState()
    val f = state.filter
    val side = Modifier.padding(horizontal = ScreenPadding)
    val activeCount = (if (f.category != null) 1 else 0) + (if (f.type != null) 1 else 0)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { SearchBar(f.query, feed::setQuery, side) }

        // ---------- tab kategori (geser) ----------
        item {
            val tabs = listOf<String?>(null) + feed.config.categories
            LazyRow(
                contentPadding = PaddingValues(horizontal = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                items(tabs, key = { it ?: "__all" }) { c ->
                    val sel = f.category == c
                    Column(
                        Modifier.clickable { feed.applyFilter(c, f.type) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            c?.let(::categoryShortName) ?: "Semua",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (sel) FontWeight.SemiBold else null,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .width(24.dp)
                                .height(3.dp)
                                .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
                        )
                    }
                }
            }
        }

        // ---------- tombol Filter + chip filter aktif ----------
        item {
            Row(
                side.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterButton(activeCount, onOpenFilter)
            }
        }
        if (activeCount > 0) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    f.category?.let { c -> item { ActiveChip(c) { feed.applyFilter(null, f.type) } } }
                    f.type?.let { t ->
                        item { ActiveChip(if (t == TaskType.ONLINE) "Online" else "Tatap muka") { feed.applyFilter(f.category, null) } }
                    }
                }
            }
        }

        // ---------- daftar ----------
        item {
            Text(
                "${state.tasks?.size ?: 0} tugas terbuka",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = side.padding(top = 16.dp, bottom = 4.dp),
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
            else -> {
                item { Hairline(side) }
                items(tasks, key = { it.id }) { task ->
                    TaskCard(task, onClick = { onOpenTask(task.id) }, showDivider = task.id != tasks.last().id)
                }
            }
        }
    }
}

/** Tombol Filter berbentuk pill; terisi primary + angka saat ada filter aktif. */
@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    val active = activeCount > 0
    val fg = if (active) Color.White else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.height(40.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Tune, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Filter", style = MaterialTheme.typography.labelLarge, color = fg)
            if (active) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(20.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Text("$activeCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** Chip filter aktif dengan tombol hapus. */
@Composable
private fun ActiveChip(label: String, onRemove: () -> Unit) {
    Surface(onClick = onRemove, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.height(36.dp)) {
        Row(Modifier.padding(start = 14.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Outlined.Close, contentDescription = "Hapus filter", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}
