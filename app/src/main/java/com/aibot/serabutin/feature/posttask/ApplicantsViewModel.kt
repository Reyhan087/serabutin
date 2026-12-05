package com.aibot.serabutin.feature.posttask

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApplicantsUiState(
    val task: Task? = null,
    val applicants: List<TaskApplication>? = null,   // null = memuat
    val confirm: TaskApplication? = null,           // pelamar yang akan dipilih (dialog konfirmasi)
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

/** S-17 Daftar Pelamar + Pilih Penggarap. taskId dari argumen navigasi "applicants/{taskId}". */
class ApplicantsViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val taskId: String = checkNotNull(savedStateHandle["taskId"])

    private val _state = MutableStateFlow(ApplicantsUiState())
    val state: StateFlow<ApplicantsUiState> = _state

    init {
        viewModelScope.launch {
            AppContainer.taskRepository.observeTask(taskId).collect { t -> _state.update { it.copy(task = t) } }
        }
        viewModelScope.launch {
            AppContainer.applicationRepository.observeForTask(taskId)
                .catch { e -> _state.update { it.copy(applicants = emptyList(), error = "Gagal memuat pelamar: ${e.message}") } }
                .collect { list -> _state.update { it.copy(applicants = list) } }
        }
    }

    fun askChoose(app: TaskApplication) = _state.update { it.copy(confirm = app, error = null) }
    fun dismissConfirm() = _state.update { it.copy(confirm = null) }

    fun choose() {
        val app = _state.value.confirm ?: return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { AppContainer.taskRepository.chooseWorker(taskId, app.workerId) }
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, confirm = null) }
                    val t = _state.value.task
                    AppContainer.notificationRepository.send(
                        app.workerId, t?.posterId, "Kamu terpilih!", "Kamu dipilih mengerjakan \"${t?.title}\". Buka tab Aktivitas.", taskId,
                    )
                }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, confirm = null, error = PostTaskViewModel.friendly(e)) } }
        }
    }
}
