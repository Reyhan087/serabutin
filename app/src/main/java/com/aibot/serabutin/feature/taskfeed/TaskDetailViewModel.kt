package com.aibot.serabutin.feature.taskfeed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskApplication
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailUiState(
    val loading: Boolean = true,
    val task: Task? = null,
    val myApplication: TaskApplication? = null,
    val me: User? = null,
    val showApplyDialog: Boolean = false,
    val note: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,
) {
    val isMine: Boolean get() = task != null && me != null && task.posterId == me.uid
}

/** S-07 Detail Tugas + S-08 Lamar. taskId diambil dari argumen navigasi "task/{taskId}". */
class TaskDetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val taskId: String = checkNotNull(savedStateHandle["taskId"])
    private val uid = AppContainer.authRepository.currentUid
    val config = AppConfig()

    private val _state = MutableStateFlow(TaskDetailUiState())
    val state: StateFlow<TaskDetailUiState> = _state

    init {
        viewModelScope.launch {
            AppContainer.taskRepository.observeTask(taskId).collect { t ->
                _state.update { it.copy(task = t, loading = false) }
            }
        }
        uid?.let { u ->
            viewModelScope.launch {
                val me = runCatching { AppContainer.userRepository.getUser(u) }.getOrNull()
                _state.update { it.copy(me = me) }
            }
            viewModelScope.launch {
                AppContainer.applicationRepository.observeMine(taskId, u).collect { a ->
                    _state.update { it.copy(myApplication = a) }
                }
            }
        }
    }

    fun openApply() {
        val s = _state.value
        val reason = when {
            s.me == null -> "Profil belum termuat, coba lagi"
            s.me.suspended -> "Akunmu sedang dibekukan Admin"
            s.task?.type == TaskType.ONSITE && s.me.level < config.faceToFaceMinLevel ->
                "Tugas tatap muka hanya untuk akun Level ${config.faceToFaceMinLevel}. Verifikasi akunmu dulu."
            else -> null
        }
        _state.update { if (reason != null) it.copy(error = reason) else it.copy(showApplyDialog = true, error = null) }
    }

    fun closeApply() = _state.update { it.copy(showApplyDialog = false) }
    fun onNote(v: String) = _state.update { it.copy(note = v.take(500), error = null) }
    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    fun submitApply() {
        val s = _state.value
        val me = s.me ?: return
        if (s.note.trim().length < 10) {
            _state.update { it.copy(error = "Tulis pesan minimal 10 huruf, misalnya pengalamanmu") }
            return
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { AppContainer.applicationRepository.apply(taskId, me, s.note.trim()) }
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, showApplyDialog = false, message = "Lamaran terkirim") }
                    AppContainer.notificationRepository.send(
                        s.task?.posterId, me.uid, "Pelamar baru", "${me.displayName} melamar \"${s.task?.title}\"", taskId,
                    )
                }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = PostTaskViewModel.friendly(e)) } }
        }
    }
}
