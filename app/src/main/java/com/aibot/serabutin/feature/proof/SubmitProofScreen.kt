package com.aibot.serabutin.feature.proof

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import com.aibot.serabutin.core.designsystem.IconLabel
import androidx.activity.compose.rememberLauncherForActivityResult
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.UriImage
import com.aibot.serabutin.domain.model.TaskStatus

@Composable
fun SubmitProofScreen(onBack: () -> Unit, onDone: () -> Unit, viewModel: SubmitProofViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.done) { if (state.done) onDone() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(viewModel.maxPhotos)
    ) { uris -> viewModel.addPhotos(uris) }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        BackButton(onClick = onBack, enabled = !state.isSubmitting)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Kirim Hasil Kerja", style = MaterialTheme.typography.headlineSmall)
            state.task?.let { Text(it.title, style = MaterialTheme.typography.titleMedium) }

            val task = state.task
            if (task != null && task.status == TaskStatus.REVISION && !task.revisionNote.isNullOrBlank()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Permintaan revisi ke-${task.revisionCount}", style = MaterialTheme.typography.titleSmall)
                        Text(task.revisionNote, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Text(
                "Foto hasil kerja (maks. ${viewModel.maxPhotos}). Untuk tugas online, kirim screenshot atau foto hasilnya.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.photos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.photos) { uri ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            UriImage(uri, Modifier.size(96.dp))
                            TextButton(onClick = { viewModel.removePhoto(uri) }, enabled = !state.isSubmitting) { Text("Hapus") }
                        }
                    }
                }
            }
            if (state.photos.size < viewModel.maxPhotos) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                ) { IconLabel(Icons.Outlined.PhotoLibrary, "Pilih foto dari galeri") }
            }

            OutlinedTextField(
                value = state.note, onValueChange = viewModel::onNote,
                label = { Text("Catatan untuk pemberi tugas") },
                placeholder = { Text("Contoh: Poster sudah jadi 2 versi, file asli dikirim lewat link Drive") },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
            state.progress?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(
            onClick = viewModel::submit,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) { Text(if (state.isSubmitting) "Mengirim..." else "Kirim hasil") }
    }
}
