package com.aibot.serabutin.feature.taskfeed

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun TaskFeedScreen(
    onOpenTask: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
    viewModel: TaskFeedViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val f = state.filter

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- header ----------
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Halo, ${state.me?.displayName?.substringBefore(' ') ?: ""} 👋",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Ada tugas apa hari ini?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    NotificationBell(onClick = onOpenNotifications)
                }
            }
        }

        // ---------- cari ----------
        item {
            OutlinedTextField(
                value = f.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Cari tugas, kategori, atau lokasi") },
                leadingIcon = { Text("🔍") },
                trailingIcon = {
                    if (f.query.isNotEmpty()) TextButton(onClick = { viewModel.setQuery("") }) { Text("✕") }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                "🛡  Bayaran ditahan aman sampai pekerjaan disetujui.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // ---------- dompet ringkas ----------
        if (!state.isFiltering) item { WalletSummary(state.wallet?.available, state.wallet?.held, onOpenWallet) }

        // ---------- kategori ----------
        item { SectionTitle("Pilih kategori", if (f.category != null || f.type != null) "Reset" else null, viewModel::clearFilter) }
        item { CategoryGrid(viewModel.config.categories, f.category, viewModel::toggleCategory) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = f.type == null, onClick = { viewModel.setType(null) }, label = { Text("Semua") })
                FilterChip(selected = f.type == TaskType.ONLINE, onClick = { viewModel.setType(TaskType.ONLINE) }, label = { Text("Online") })
                FilterChip(selected = f.type == TaskType.ONSITE, onClick = { viewModel.setType(TaskType.ONSITE) }, label = { Text("Tatap muka") })
            }
        }

        // ---------- peluang buat kamu ----------
        if (!state.isFiltering && state.forYou.isNotEmpty()) {
            item { SectionTitle("Peluang buat kamu") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.forYou, key = { "fy-" + it.id }) { t -> TaskCardCompact(t, onClick = { onOpenTask(t.id) }) }
                }
            }
        }

        // ---------- baru diposting ----------
        item { SectionTitle(if (state.isFiltering) "Hasil (${state.tasks?.size ?: 0})" else "Baru diposting") }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        val tasks = state.tasks
        when {
            tasks == null -> item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            tasks.isEmpty() -> item {
                Text(
                    if (state.isFiltering) "Tidak ada tugas yang cocok. Coba kata lain atau reset filter."
                    else "Belum ada tugas terbuka. Cek lagi nanti, atau pasang tugasmu sendiri lewat tombol ➕.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> items(tasks, key = { it.id }) { task -> TaskCard(task, onClick = { onOpenTask(task.id) }) }
        }

        // ---------- penggarap teraktif ----------
        if (!state.isFiltering && state.topWorkers.isNotEmpty()) {
            item { Spacer(Modifier.height(4.dp)) }
            item { TopWorkers(state.topWorkers) }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action, color = MaterialTheme.colorScheme.secondary) }
    }
}

@Composable
private fun WalletSummary(available: Long?, held: Long?, onOpenWallet: () -> Unit) {
    Card(
        onClick = onOpenWallet,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Saldo tersedia", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                Text(
                    available?.let(::formatRupiah) ?: "…",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                if ((held ?: 0L) > 0) {
                    Text(
                        "Ditahan untuk tugas: ${formatRupiah(held ?: 0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    )
                }
            }
            FilledTonalButton(onClick = onOpenWallet) { Text("Top-up") }
        }
    }
}

@Composable
private fun CategoryGrid(categories: List<String>, selected: String?, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    val st = categoryStyle(c)
                    val isSel = selected == c
                    Card(
                        onClick = { onPick(c) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSel) st.tint.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(st.icon, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                categoryShortName(c),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSel) FontWeight.Bold else null,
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
private fun TopWorkers(users: List<User>) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Penggarap teraktif", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            users.forEachIndexed { i, u ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (i == 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHighest,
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
                        Text(u.displayName + if (u.level >= 2) " ✓" else "", style = MaterialTheme.typography.titleSmall)
                        Text("${u.tasksCompleted} tugas selesai", style = MaterialTheme.typography.bodySmall)
                    }
                    if (u.ratingCount > 0) {
                        Text("⭐ %.1f".format(u.ratingSum.toDouble() / u.ratingCount), color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
