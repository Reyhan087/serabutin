package com.aibot.serabutin.feature.taskfeed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import com.aibot.serabutin.feature.notifications.NotificationBell
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.domain.model.TaskType

@Composable
fun TaskFeedScreen(onOpenTask: (String) -> Unit, onOpenNotifications: () -> Unit, viewModel: TaskFeedViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 24.dp)) {
                Text("Cari Tugas", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                NotificationBell(onClick = onOpenNotifications)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = state.type == null, onClick = { viewModel.setType(null) }, label = { Text("Semua") }) }
                item { FilterChip(selected = state.type == TaskType.ONLINE, onClick = { viewModel.setType(TaskType.ONLINE) }, label = { Text("Online") }) }
                item { FilterChip(selected = state.type == TaskType.ONSITE, onClick = { viewModel.setType(TaskType.ONSITE) }, label = { Text("Tatap muka") }) }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = state.category == null, onClick = { viewModel.setCategory(null) }, label = { Text("Semua kategori") }) }
                items(viewModel.config.categories) { c ->
                    FilterChip(selected = state.category == c, onClick = { viewModel.setCategory(c) }, label = { Text(c) })
                }
            }
        }

        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        val tasks = state.tasks
        when {
            tasks == null -> item { CircularProgressIndicator() }
            tasks.isEmpty() -> item {
                Text(
                    "Belum ada tugas terbuka yang cocok. Coba ubah filter, atau cek lagi nanti.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            else -> items(tasks, key = { it.id }) { task -> TaskCard(task, onClick = { onOpenTask(task.id) }) }
        }
    }
}
