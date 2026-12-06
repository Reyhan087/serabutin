package com.aibot.serabutin.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.pressClickable
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.model.ServiceReport

/** Antrian Laporan Jasa di konsol admin: daftar laporan terbuka, lalu detail dengan keputusan. */
@Composable
internal fun ReportsSection(viewModel: AdminReportsViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.selected != null) { viewModel.close() }

    if (state.selected == null) ReportList(state, viewModel) else ReportDetail(state, viewModel)

    if (state.confirmRemove) {
        AlertDialog(
            onDismissRequest = viewModel::cancelRemove,
            title = { Text("Hapus jasa ini?") },
            text = {
                Text("Jasa \"${state.selected?.serviceTitle}\" akan dihapus permanen dan tidak bisa dikembalikan. Pemilik dan pelapor akan diberi tahu.")
            },
            confirmButton = {
                Button(
                    onClick = viewModel::removeService,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Hapus jasa") }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelRemove) { Text("Batal") } },
        )
    }
}

@Composable
private fun ReportList(state: AdminReportsUiState, vm: AdminReportsViewModel) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) } }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
        val list = state.open
        when {
            list == null -> item { CircularProgressIndicator() }
            list.isEmpty() -> item {
                Text("Tidak ada laporan yang menunggu.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> items(list, key = { it.id }) { r -> ReportCard(r, sameCount = list.count { it.serviceId == r.serviceId }) { vm.open(r) } }
        }
    }
}

@Composable
private fun ReportCard(r: ServiceReport, sameCount: Int, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().pressClickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(r.serviceTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(r.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            if (r.detail.isNotBlank()) {
                Text("\"${r.detail}\"", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val extra = if (sameCount > 1) " · $sameCount laporan untuk jasa ini" else ""
            Text(
                "Oleh ${r.reporterName.ifBlank { "pengguna" }} · ${timeAgo(r.createdAt)}$extra",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReportDetail(state: AdminReportsUiState, vm: AdminReportsViewModel) {
    val r = state.selected ?: return
    val s = state.service
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { BackButton(onClick = vm::close, label = "Antrian laporan", enabled = !state.isSubmitting) }
        item { Text(r.serviceTitle, style = MaterialTheme.typography.titleLarge) }
        item { Text("Milik ${r.ownerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        // ---------- isi laporan ----------
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Alasan: ${r.reason}", style = MaterialTheme.typography.titleSmall)
                    if (r.detail.isNotBlank()) Text(r.detail, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Dilaporkan ${r.reporterName.ifBlank { "pengguna" }} · ${timeAgo(r.createdAt)}" +
                            if (state.sameServiceCount > 1) " · total ${state.sameServiceCount} laporan" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // ---------- isi jasa ----------
        item { Text("Isi jasa", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        when {
            state.loadingService -> item { CircularProgressIndicator() }
            s == null -> item { Text("Jasa ini sudah tidak ada (mungkin dihapus pemiliknya).", style = MaterialTheme.typography.bodySmall) }
            else -> {
                item {
                    Text(
                        "${s.category} · mulai dari ${formatRupiah(s.priceFrom)}" + if (!s.active) " · nonaktif" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item { Text(s.description, style = MaterialTheme.typography.bodyMedium) }
                if (s.photoUrls.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(s.photoUrls) { url -> RemoteImage(url, Modifier.size(120.dp).clip(RoundedCornerShape(12.dp))) }
                        }
                    }
                }
                s.activePackages.forEach { p ->
                    item { Text("• ${p.name}: ${formatRupiah(p.price)}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        // ---------- keputusan ----------
        item {
            OutlinedTextField(
                value = state.note, onValueChange = vm::onNote,
                label = { Text("Alasan keputusan") },
                placeholder = { Text("Contoh: Jasa meminta transfer di luar aplikasi") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = vm::dismiss, enabled = !state.isSubmitting, shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Tolak laporan") }
                Button(
                    onClick = vm::askRemove, enabled = !state.isSubmitting && s != null, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(if (state.isSubmitting) "Memproses…" else "Hapus jasa") }
            }
        }
    }
}
