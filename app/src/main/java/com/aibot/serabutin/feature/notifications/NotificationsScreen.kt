package com.aibot.serabutin.feature.notifications

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.data.repository.AppNotification
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private val repo = AppContainer.notificationRepository

    val items: StateFlow<List<AppNotification>?> =
        (uid?.let { repo.observe(it) } ?: emptyFlow())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun markRead(n: AppNotification) {
        val u = uid ?: return
        if (!n.read) viewModelScope.launch { repo.markRead(u, n.id) }
    }

    fun markAllRead() {
        val u = uid ?: return
        val unread = items.value.orEmpty().filter { !it.read }.map { it.id }
        viewModelScope.launch { repo.markAllRead(u, unread) }
    }
}

/** Ikon lonceng dengan jumlah notifikasi belum dibaca. */
@Composable
fun NotificationBell(
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    viewModel: NotificationsViewModel = viewModel(),
) {
    val items by viewModel.items.collectAsState()
    val unread = items.orEmpty().count { !it.read }
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 9) "9+" else "$unread") } }) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = "Notifikasi",
                tint = if (tint == androidx.compose.ui.graphics.Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint,
            )
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit, onOpenTask: (String) -> Unit, viewModel: NotificationsViewModel = viewModel()) {
    val items by viewModel.items.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Text("Notifikasi", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::markAllRead) { Text("Tandai dibaca") }
            }
        }
        val list = items
        when {
            list == null -> item { Text("Memuat...") }
            list.isEmpty() -> item { Text("Belum ada notifikasi.") }
            else -> items(list, key = { it.id }) { n ->
                Card(
                    onClick = {
                        viewModel.markRead(n)
                        n.taskId?.let(onOpenTask)
                    },
                    colors = if (n.read) CardDefaults.cardColors() else CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (n.read) null else FontWeight.Medium)
                        Text(n.body, style = MaterialTheme.typography.bodyMedium)
                        Text(formatDateTime(n.createdAt), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
