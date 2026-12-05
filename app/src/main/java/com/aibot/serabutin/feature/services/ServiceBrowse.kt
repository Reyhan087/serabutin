package com.aibot.serabutin.feature.services

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.ui.theme.Amber40
import com.aibot.serabutin.ui.theme.Sky50
import java.util.Locale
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
                ServiceBrowseCard(s, state.owners[s.ownerId], onClick = { onOpenService(s.id) })
            }
        }
    }
}

/**
 * Kartu jasa di Cari jasa: foto sampul tinggi di kiri (portofolio pertama, atau ikon kategori),
 * di kanan label "Jasa [kategori]", judul, harga mulai, rating, estimasi, lokasi, penyedia.
 */
@Composable
private fun ServiceBrowseCard(s: Service, owner: User?, onClick: () -> Unit) {
    val style = categoryStyle(s.category)
    val shape = RoundedCornerShape(20.dp)
    val cheapest = s.activePackages.minByOrNull { it.price }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            // Ukuran tetap: foto portrait tidak boleh membuat kartu jadi tinggi (gambar dipotong rapi).
            Modifier.size(width = 112.dp, height = 156.dp)
                .clip(RoundedCornerShape(16.dp)).background(style.tint.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            val cover = s.photoUrls.firstOrNull()
            if (cover != null) {
                RemoteImage(cover, Modifier.fillMaxSize())
            } else {
                Box(Modifier.size(56.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(style.icon, contentDescription = null, tint = style.tint, modifier = Modifier.size(28.dp))
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "Jasa ${s.category}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clip(CircleShape).background(Sky50)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mulai ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatRupiahShort(s.priceFrom), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            val rating = when {
                owner == null -> null
                owner.ratingCount == 0L -> "Belum ada ulasan"
                else -> String.format(Locale.forLanguageTag("id-ID"), "%.1f (%d ulasan)", owner.ratingSum.toDouble() / owner.ratingCount, owner.ratingCount)
            }
            if (rating != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (owner!!.ratingCount > 0) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = Amber40, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(rating, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            cheapest?.estimate?.takeIf { it.isNotBlank() }?.let { Meta(Icons.Outlined.Schedule, it) }
            Meta(Icons.Outlined.LocationOn, s.place())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Meta(Icons.Outlined.PersonOutline, s.ownerName) }
                if (s.ownerLevel >= 2) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Terverifikasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
