package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.ui.theme.Sky50

// Bagian bersama tab Cari (segmen Tugas dan Jasa).

/** Tab kategori yang bisa digeser: teks + garis bawah pada yang terpilih. */
@Composable
fun CategoryTabs(
    categories: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = true,   // false = kategori dipilih lewat Filter, tidak ada tab yang bergaris
) {
    val tabs = listOf<String?>(null) + categories
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        modifier = modifier,
    ) {
        items(tabs, key = { it ?: "__all" }) { c ->
            val sel = highlight && selected == c
            Column(
                Modifier.width(IntrinsicSize.Max).clickable { onSelect(c) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    c ?: "Semua",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (sel) FontWeight.SemiBold else null,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(3.dp)
                        .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
                )
            }
        }
    }
}

/** Baris tombol "Urutkan" dan "Filter" (angka = jumlah filter aktif). */
@Composable
fun SortFilterRow(sortLabel: String, onSort: () -> Unit, filterCount: Int, onFilter: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(Icons.AutoMirrored.Outlined.Sort, sortLabel, active = false, onClick = onSort)
        PillButton(
            Icons.Outlined.Tune,
            if (filterCount > 0) "Filter ($filterCount)" else "Filter",
            active = filterCount > 0,
            onClick = onFilter,
        )
    }
}

@Composable
private fun PillButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val fg = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) Sky50 else Color.White,
        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.height(44.dp),
    ) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}

/** Chip filter aktif di bawah Urutkan/Filter: ikon opsional, label, tombol x untuk menghapus. */
@Composable
fun ActiveFilterChips(chips: List<Triple<String, ImageVector?, () -> Unit>>, modifier: Modifier = Modifier) {
    if (chips.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        items(chips, key = { it.first }) { (label, icon, onRemove) ->
            Surface(
                onClick = onRemove,
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.height(40.dp),
            ) {
                Row(Modifier.padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Outlined.Close, contentDescription = "Hapus filter $label", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** Bottom sheet pilihan urutan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortSheet(options: List<String>, selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Urutkan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = ScreenPadding).padding(bottom = 8.dp))
            options.forEachIndexed { i, label ->
                val sel = i == selected
                Row(
                    Modifier.fillMaxWidth().clickable { onSelect(i) }.padding(horizontal = ScreenPadding, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (sel) FontWeight.SemiBold else null,
                        modifier = Modifier.weight(1f),
                    )
                    if (sel) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/**
 * Kartu daftar di tab Cari: kotak kategori di kiri (ikon + nama), lalu judul, harga + label status,
 * lokasi + waktu, dan nama pemilik + tanda terverifikasi.
 */
@Composable
fun BrowseCard(
    category: String,
    title: String,
    price: String,
    priceSuffix: String?,
    badge: String,
    place: String,
    time: String,
    owner: String,
    verified: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = categoryStyle(category)
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .height(IntrinsicSize.Min)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- kotak kategori ----------
        Column(
            Modifier.width(84.dp).fillMaxHeight().heightIn(min = 108.dp)
                .clip(RoundedCornerShape(16.dp)).background(style.tint.copy(alpha = 0.10f)).padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(48.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Icon(style.icon, contentDescription = null, tint = style.tint, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                categoryShortName(category),
                style = MaterialTheme.typography.labelMedium,
                color = style.tint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // ---------- isi ----------
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(price, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                if (priceSuffix != null) {
                    Text(" $priceSuffix", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Meta(Icons.Outlined.LocationOn, place, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Meta(Icons.Outlined.Schedule, time)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Meta(Icons.Outlined.PersonOutline, owner, Modifier.weight(1f))
                if (verified) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Terverifikasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
