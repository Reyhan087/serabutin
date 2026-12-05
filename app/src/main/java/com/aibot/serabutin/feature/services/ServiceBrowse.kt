package com.aibot.serabutin.feature.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.ActiveFilterChips
import com.aibot.serabutin.core.designsystem.BrowseCard
import com.aibot.serabutin.feature.mytasks.activeChips
import com.aibot.serabutin.core.designsystem.CategoryTabs
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SortFilterRow
import com.aibot.serabutin.core.util.formatRupiahShort
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.feature.taskfeed.BrowseSort

/** Segmen "Cari jasa" di tab Cari: tab kategori, Urutkan + Filter, lalu kartu jasa. Kolom cari ada di TasksScreen. */
@Composable
fun ServiceBrowse(
    onOpenService: (String) -> Unit,
    onOpenSort: () -> Unit,
    onOpenFilter: () -> Unit,
    vm: ServiceListViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val side = Modifier.padding(horizontal = ScreenPadding)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CategoryTabs(vm.config.categories, state.category, vm::setCategory, highlight = !state.categoryFromFilter) }
        item { SortFilterRow(if (state.sort == BrowseSort.NEWEST) "Urutkan" else state.sort.serviceLabel, onOpenSort, state.filterCount, onOpenFilter) }
        if (state.filterCount > 0) {
            item {
                ActiveFilterChips(
                    activeChips(
                        category = state.category.takeIf { state.categoryFromFilter },
                        type = state.type,
                        onClearCategory = { vm.applyFilter(null, state.type) },
                        onClearType = { vm.applyFilter(state.category.takeIf { state.categoryFromFilter }, null) },
                    ),
                )
            }
        }
        val list = state.filtered
        item {
            Text(
                "${list?.size ?: 0} jasa tersedia",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = side,
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        when {
            list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            list.isEmpty() -> item {
                Text(
                    if (state.query.isNotBlank() || state.category != null || state.type != null) "Tidak ada jasa yang cocok. Coba kata lain atau ubah filter."
                    else "Belum ada jasa yang ditawarkan. Jadilah yang pertama lewat tombol Buat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 4.dp),
                )
            }
            else -> items(list, key = { it.id }) { s ->
                BrowseCard(
                    category = s.category,
                    title = s.title,
                    price = "Mulai ${formatRupiahShort(s.priceFrom)}",
                    priceSuffix = null,
                    badge = if (s.activePackages.size > 1) "${s.activePackages.size} paket" else "Jasa",
                    place = s.place(),
                    time = timeAgo(s.createdAt),
                    owner = s.ownerName,
                    verified = s.ownerLevel >= 2,
                    onClick = { onOpenService(s.id) },
                )
            }
        }
    }
}
