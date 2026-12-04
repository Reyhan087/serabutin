package com.aibot.serabutin.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.data.repository.SafeSession
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Dispute
import com.aibot.serabutin.domain.model.Proof
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProgressDialog { APPROVE, REVISION, CLAIM, DISPUTE }

data class TaskProgressUiState(
    val task: Task? = null,
    val worker: User? = null,
    val proofs: List<Proof> = emptyList(),
    val safeSession: SafeSession? = null,
    val dispute: Dispute? = null,
    val dialog: ProgressDialog? = null,
    val revisionNote: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

/** S-10 Pengerjaan (sisi penggarap) dan S-18 Tinjau Hasil (sisi pemberi tugas) dalam satu layar. */
class TaskProgressViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    val taskId: String = checkNotNull(savedStateHandle["taskId"])
    val myUid: String? = AppContainer.authRepository.currentUid
    val config = AppConfig()
    private val repo = AppContainer.taskRepository

    private val _state = MutableStateFlow(TaskProgressUiState())
    val state: StateFlow<TaskProgressUiState> = _state

    init {
        viewModelScope.launch {
            repo.observeTask(taskId).collect { t ->
                _state.update { it.copy(task = t) }
                val wid = t?.workerId
                if (wid != null && _state.value.worker?.uid != wid) {
                    val w = runCatching { AppContainer.userRepository.getUser(wid) }.getOrNull()
                    _state.update { it.copy(worker = w) }
                }
            }
        }
        viewModelScope.launch {
            repo.observeProofs(taskId).collect { p -> _state.update { it.copy(proofs = p) } }
        }
        viewModelScope.launch {
            AppContainer.disputeRepository.observe(taskId).collect { d -> _state.update { it.copy(dispute = d) } }
        }
        viewModelScope.launch {
            AppContainer.safeSessionRepository.observe(taskId).collect { s -> _state.update { it.copy(safeSession = s) } }
        }
    }

    fun open(d: ProgressDialog) = _state.update { it.copy(dialog = d, error = null, revisionNote = "") }
    fun closeDialog() = _state.update { it.copy(dialog = null) }
    fun onRevisionNote(v: String) = _state.update { it.copy(revisionNote = v.take(500), error = null) }
    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    fun confirm() {
        val s = _state.value
        val d = s.dialog ?: return
        if ((d == ProgressDialog.REVISION || d == ProgressDialog.DISPUTE) && s.revisionNote.trim().length < 10) {
            _state.update { it.copy(error = "Jelaskan alasannya (minimal 10 huruf)") }
            return
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching {
                when (d) {
                    ProgressDialog.APPROVE, ProgressDialog.CLAIM -> repo.release(taskId)
                    ProgressDialog.REVISION -> repo.requestRevision(taskId, s.revisionNote.trim())
                    ProgressDialog.DISPUTE -> {
                        val u = myUid ?: error("Belum masuk")
                        val name = AppContainer.userRepository.getUser(u)?.displayName.orEmpty()
                        AppContainer.disputeRepository.open(taskId, u, name, s.revisionNote.trim())
                    }
                }
            }.onSuccess {
                val msg = when (d) {
                    ProgressDialog.APPROVE -> "Hasil disetujui, dana sudah diteruskan ke penggarap"
                    ProgressDialog.CLAIM -> "Pembayaran diklaim, dana masuk ke Dompet"
                    ProgressDialog.REVISION -> "Permintaan revisi terkirim"
                    ProgressDialog.DISPUTE -> "Sengketa diajukan. Dana tetap ditahan sampai Admin memutus."
                }
                _state.update { it.copy(isSubmitting = false, dialog = null, message = msg) }
            }.onFailure { e ->
                _state.update { it.copy(isSubmitting = false, error = PostTaskViewModel.friendly(e)) }
            }
        }
    }
}
