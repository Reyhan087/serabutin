package com.aibot.serabutin.feature.proof

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubmitProofUiState(
    val task: Task? = null,
    val photos: List<Uri> = emptyList(),
    val note: String = "",
    val isSubmitting: Boolean = false,
    val progress: String? = null,     // mis. "Mengunggah foto 2 dari 3"
    val error: String? = null,
    val done: Boolean = false,
)

/** S-12 Kirim Bukti: foto hasil kerja (diunggah ke Cloudinary) + catatan. */
class SubmitProofViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val taskId: String = checkNotNull(savedStateHandle["taskId"])
    private val uid = AppContainer.authRepository.currentUid
    val maxPhotos = AppConfig().maxProofPhotos

    private val _state = MutableStateFlow(SubmitProofUiState())
    val state: StateFlow<SubmitProofUiState> = _state

    init {
        viewModelScope.launch {
            AppContainer.taskRepository.observeTask(taskId).collect { t -> _state.update { it.copy(task = t) } }
        }
    }

    fun addPhotos(uris: List<Uri>) = _state.update {
        it.copy(photos = (it.photos + uris).distinct().take(maxPhotos), error = null)
    }

    fun removePhoto(uri: Uri) = _state.update { it.copy(photos = it.photos - uri) }
    fun onNote(v: String) = _state.update { it.copy(note = v.take(1000), error = null) }

    fun submit() {
        val s = _state.value
        val u = uid ?: return
        when {
            s.photos.isEmpty() -> { _state.update { it.copy(error = "Tambahkan minimal 1 foto hasil kerja") }; return }
            s.note.trim().length < 5 -> { _state.update { it.copy(error = "Tulis catatan singkat tentang hasilnya") }; return }
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val urls = s.photos.mapIndexed { i, uri ->
                    _state.update { it.copy(progress = "Mengunggah foto ${i + 1} dari ${s.photos.size}...") }
                    AppContainer.cloudinaryUploader.upload(uri, "serabutin/proofs/$taskId")
                }
                _state.update { it.copy(progress = "Menyimpan...") }
                AppContainer.taskRepository.submitProof(taskId, u, urls, s.note.trim())
            }.onSuccess {
                val t = _state.value.task
                AppContainer.notificationRepository.send(
                    t?.posterId, u, "Hasil kerja dikirim", "Penggarap mengirim hasil \"${t?.title}\". Tinjau sekarang.", taskId,
                )
                _state.update { it.copy(isSubmitting = false, progress = null, done = true) }
            }.onFailure { e ->
                _state.update { it.copy(isSubmitting = false, progress = null, error = PostTaskViewModel.friendly(e)) }
            }
        }
    }
}
