package com.aibot.serabutin.feature.proof

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SubmitProofScreen(onBack: () -> Unit, onDone: () -> Unit, viewModel: SubmitProofViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.done) { if (state.done) onDone() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(viewModel.maxPhotos)
    ) { uris -> viewModel.addPhotos(uris) }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        TextButton(onClick = onBack, enabled = !state.isSubmitting) { Text("← Kembali") }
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
                            LocalThumb(uri, Modifier.size(96.dp))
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
                ) { Text("📷 Pilih foto dari galeri") }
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

/** Pratinjau foto dari galeri (dikecilkan dulu supaya ringan). */
@Composable
private fun LocalThumb(uri: Uri, modifier: Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = AppContainer.cloudinaryUploader.compress(uri, maxSide = 300, quality = 70)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier) {
        bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}
