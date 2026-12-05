package com.aibot.serabutin.feature.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.domain.model.Service

/** Jasa saya: daftar jasa yang saya tawarkan, bisa diubah, dinonaktifkan, atau dihapus. */
@Composable
fun MyServicesScreen(
    onBack: () -> Unit,
    onNewService: () -> Unit,
    onEditService: (String) -> Unit,
    onOpenService: (String) -> Unit,
    vm: MyServicesViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    var confirmDelete by remember { mutableStateOf<Service?>(null) }
    val side = Modifier.padding(horizontal = ScreenPadding)

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp)) { BackButton(onClick = onBack, label = "Aktivitas") }
        PageHeader("Jasa saya") {
            TextButton(onClick = onNewService) { IconLabel(Icons.Outlined.Add, "Tawarkan jasa") }
        }
        Text(
            "Jasa yang kamu tawarkan. Jasa nonaktif tidak muncul di pencarian.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = side.padding(bottom = 4.dp),
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = side.padding(top = 8.dp)) }
        val list = state.list
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
            when {
                list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                list.isEmpty() -> item {
                    Column(side.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Kamu belum menawarkan jasa. Tawarkan keahlianmu supaya orang bisa langsung memesan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onNewService) { Text("Tawarkan jasa pertama") }
                    }
                }
                else -> {
                    item { Hairline(side) }
                    items(list, key = { it.id }) { s ->
                        val busy = state.busyId == s.id
                        ServiceRow(s, onClick = { onOpenService(s.id) }, showDivider = false, showOwner = false)
                        Row(
                            Modifier.fillMaxWidth().padding(start = ScreenPadding + 58.dp, end = ScreenPadding, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val small = PaddingValues(horizontal = 14.dp)
                            val h = Modifier.height(36.dp)
                            OutlinedButton(onClick = { onEditService(s.id) }, enabled = !busy, contentPadding = small, modifier = h) { Text("Ubah") }
                            OutlinedButton(onClick = { vm.setActive(s, !s.active) }, enabled = !busy, contentPadding = small, modifier = h) {
                                Text(if (s.active) "Nonaktifkan" else "Aktifkan")
                            }
                            TextButton(onClick = { confirmDelete = s }, enabled = !busy, contentPadding = small, modifier = h) {
                                Text("Hapus", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (!s.active) {
                            Text(
                                "Nonaktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = ScreenPadding + 58.dp, bottom = 12.dp),
                            )
                        }
                        Hairline(side)
                    }
                }
            }
        }
    }

    confirmDelete?.let { s ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Hapus jasa?") },
            text = { Text("\"${s.title}\" akan dihapus permanen. Kalau hanya ingin berhenti sementara, pilih Nonaktifkan.") },
            confirmButton = { Button(onClick = { vm.delete(s); confirmDelete = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Batal") } },
        )
    }
}
