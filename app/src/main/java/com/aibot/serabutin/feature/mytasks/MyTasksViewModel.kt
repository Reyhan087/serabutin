package com.aibot.serabutin.feature.mytasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyTasksUiState(
    val posted: List<Task>? = null,     // null = masih memuat
    val working: List<Task> = emptyList(),
    val busyTaskId: String? = null,     // tugas yang sedang diproses (tombolnya dimatikan)
    val error: String? = null,
    val message: String? = null,
)

/** S-09 Tugas Saya (versi awal): tugas yang saya pasang, plus Terbitkan / Batalkan / Hapus draf. */
class MyTasksViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private val repo = AppContainer.taskRepository

    private val _state = MutableStateFlow(MyTasksUiState())
    val state: StateFlow<MyTasksUiState> = _state

    init {
        uid?.let { u ->
            viewModelScope.launch {
                repo.observePostedBy(u)
                    .catch { e -> _state.update { it.copy(posted = emptyList(), error = "Gagal memuat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(posted = list) } }
            }
            viewModelScope.launch {
                repo.observeWorkingOn(u)
                    .catch { e -> _state.update { it.copy(error = "Gagal memuat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(working = list) } }
            }
        }
    }

    fun publish(taskId: String) = perform(taskId, "Tugas diterbitkan") { repo.publish(taskId, it) }
    fun cancel(taskId: String) = perform(taskId, "Tugas dibatalkan, dana dikembalikan") { repo.cancel(taskId, it) }
    fun deleteDraft(taskId: String) = perform(taskId, "Draf dihapus") { repo.deleteDraft(taskId) }
    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    private fun perform(taskId: String, success: String, action: suspend (String) -> Unit) {
        val u = uid ?: return
        _state.update { it.copy(busyTaskId = taskId, error = null, message = null) }
        viewModelScope.launch {
            runCatching { action(u) }
                .onSuccess { _state.update { it.copy(busyTaskId = null, message = success) } }
                .onFailure { e -> _state.update { it.copy(busyTaskId = null, error = PostTaskViewModel.friendly(e)) } }
        }
    }
}
