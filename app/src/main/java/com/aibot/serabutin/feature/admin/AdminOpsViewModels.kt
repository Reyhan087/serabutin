package com.aibot.serabutin.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.data.repository.SafeSession
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Dispute
import com.aibot.serabutin.domain.model.Proof
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.Withdrawal
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDisputesUiState(
    val open: List<Dispute>? = null,
    val selected: Dispute? = null,
    val task: Task? = null,
    val proofs: List<Proof> = emptyList(),
    val safeSession: SafeSession? = null,
    val workerPct: Int = 50,
    val note: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

/** S-23 Antrian Sengketa: lihat bukti + log Mode Aman, lalu putuskan pembagian dana. */
class AdminDisputesViewModel : ViewModel() {
    private val _state = MutableStateFlow(AdminDisputesUiState())
    val state: StateFlow<AdminDisputesUiState> = _state
    private var detailJobs: List<Job> = emptyList()

    init {
        viewModelScope.launch {
            AppContainer.disputeRepository.observeOpen()
                .catch { e -> _state.update { it.copy(open = emptyList(), error = "Gagal memuat: ${e.message}") } }
                .collect { list -> _state.update { it.copy(open = list) } }
        }
    }

    fun open(d: Dispute) {
        detailJobs.forEach { it.cancel() }
        _state.update { it.copy(selected = d, task = null, proofs = emptyList(), safeSession = null, workerPct = 50, note = "", error = null, message = null) }
        detailJobs = listOf(
            viewModelScope.launch { AppContainer.taskRepository.observeTask(d.taskId).collect { t -> _state.update { it.copy(task = t) } } },
            viewModelScope.launch { AppContainer.taskRepository.observeProofs(d.taskId).collect { p -> _state.update { it.copy(proofs = p) } } },
            viewModelScope.launch { AppContainer.safeSessionRepository.observe(d.taskId).collect { s -> _state.update { it.copy(safeSession = s) } } },
        )
    }

    fun close() {
        detailJobs.forEach { it.cancel() }
        _state.update { it.copy(selected = null) }
    }

    fun onPct(p: Int) = _state.update { it.copy(workerPct = p) }
    fun onNote(v: String) = _state.update { it.copy(note = v.take(300), error = null) }

    fun resolve() {
        val s = _state.value
        val task = s.task ?: return
        if (s.note.trim().length < 5) { _state.update { it.copy(error = "Tulis alasan keputusan") }; return }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching { AppContainer.disputeRepository.resolve(task, s.workerPct, s.note.trim()) }
                .onSuccess {
                    val me = AppContainer.authRepository.currentUid
                    val body = "Sengketa \"${task.title}\" diputus: penggarap ${s.workerPct}%, pemberi tugas ${100 - s.workerPct}%."
                    AppContainer.notificationRepository.send(task.posterId, me, "Sengketa diputus", body, task.id)
                    AppContainer.notificationRepository.send(task.workerId, me, "Sengketa diputus", body, task.id)
                    detailJobs.forEach { it.cancel() }
                    _state.update { it.copy(isSubmitting = false, selected = null, message = "Sengketa \"${task.title}\" diputus") }
                }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal: ${e.message}") } }
        }
    }
}

data class AdminWithdrawalsUiState(
    val pending: List<Withdrawal>? = null,
    val busyId: String? = null,
    val error: String? = null,
    val message: String? = null,
)

/** S-24 Antrian Penarikan: Admin transfer manual lalu tandai selesai, atau tolak (saldo kembali). */
class AdminWithdrawalsViewModel : ViewModel() {
    private val repo = AppContainer.walletRepository
    private val _state = MutableStateFlow(AdminWithdrawalsUiState())
    val state: StateFlow<AdminWithdrawalsUiState> = _state

    init {
        viewModelScope.launch {
            repo.observePendingWithdrawals()
                .catch { e -> _state.update { it.copy(pending = emptyList(), error = "Gagal memuat: ${e.message}") } }
                .collect { list -> _state.update { it.copy(pending = list) } }
        }
    }

    fun markDone(w: Withdrawal) = act(w, "Penarikan ${w.name} ditandai selesai") {
        repo.markWithdrawDone(w.id)
        notify(w.uid, "Penarikan selesai", "Tarik saldo ${formatRupiah(w.amount)} ke ${w.method} sudah diproses.")
    }
    fun reject(w: Withdrawal) = act(w, "Penarikan ${w.name} ditolak, saldo dikembalikan") {
        repo.rejectWithdraw(w)
        notify(w.uid, "Penarikan ditolak", "Tarik saldo ${formatRupiah(w.amount)} ditolak. Saldo sudah dikembalikan.")
    }

    private suspend fun notify(to: String, title: String, body: String) =
        AppContainer.notificationRepository.send(to, AppContainer.authRepository.currentUid, title, body)

    private fun act(w: Withdrawal, success: String, block: suspend () -> Unit) {
        _state.update { it.copy(busyId = w.id, error = null, message = null) }
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _state.update { it.copy(busyId = null, message = success) } }
                .onFailure { e -> _state.update { it.copy(busyId = null, error = "Gagal: ${e.message}") } }
        }
    }
}

data class AdminReportsUiState(
    val open: List<com.aibot.serabutin.domain.model.ServiceReport>? = null,
    val selected: com.aibot.serabutin.domain.model.ServiceReport? = null,
    /** Jasa yang dilaporkan; null saat memuat atau kalau sudah terhapus. */
    val service: com.aibot.serabutin.domain.model.Service? = null,
    val loadingService: Boolean = false,
    val note: String = "",
    val confirmRemove: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val message: String? = null,
) {
    /** Jumlah laporan terbuka untuk jasa yang sedang dibuka. */
    val sameServiceCount: Int get() = open.orEmpty().count { it.serviceId == selected?.serviceId }
}

/** Antrian Laporan Jasa: Admin meninjau laporan, lalu menolaknya atau menghapus jasanya. */
class AdminReportsViewModel : ViewModel() {
    private val repo = AppContainer.reportRepository
    private val _state = MutableStateFlow(AdminReportsUiState())
    val state: StateFlow<AdminReportsUiState> = _state

    init {
        viewModelScope.launch {
            repo.observeOpen()
                .catch { e -> _state.update { it.copy(open = emptyList(), error = "Gagal memuat: ${e.message}") } }
                .collect { list -> _state.update { it.copy(open = list) } }
        }
    }

    fun open(r: com.aibot.serabutin.domain.model.ServiceReport) {
        _state.update { it.copy(selected = r, service = null, loadingService = true, note = "", error = null, message = null, confirmRemove = false) }
        viewModelScope.launch {
            val s = runCatching { AppContainer.serviceRepository.get(r.serviceId) }.getOrNull()
            _state.update { if (it.selected?.id == r.id) it.copy(service = s, loadingService = false) else it }
        }
    }

    fun close() = _state.update { it.copy(selected = null, confirmRemove = false) }
    fun onNote(v: String) = _state.update { it.copy(note = v.take(200), error = null) }
    fun askRemove() {
        if (_state.value.note.trim().length < 5) { _state.update { it.copy(error = "Tulis alasan keputusan") }; return }
        _state.update { it.copy(confirmRemove = true) }
    }
    fun cancelRemove() = _state.update { it.copy(confirmRemove = false) }

    /** Laporan tidak terbukti: jasa tetap tayang, pelapor diberi tahu. */
    fun dismiss() {
        val r = _state.value.selected ?: return
        val note = _state.value.note.trim()
        if (note.length < 5) { _state.update { it.copy(error = "Tulis alasan keputusan") }; return }
        submit("Laporan untuk \"${r.serviceTitle}\" ditolak") {
            repo.dismiss(r.id, note)
            notify(r.reporterId, "Laporan ditinjau", "Laporanmu untuk jasa \"${r.serviceTitle}\" sudah ditinjau dan tidak ditemukan pelanggaran. $note")
        }
    }

    /** Laporan terbukti: jasa dihapus, pemilik dan semua pelapor diberi tahu. */
    fun removeService() {
        val r = _state.value.selected ?: return
        val note = _state.value.note.trim()
        submit("Jasa \"${r.serviceTitle}\" dihapus") {
            val reporters = repo.removeService(r.serviceId, note)
            notify(r.ownerId, "Jasa dihapus admin", "Jasamu \"${r.serviceTitle}\" dihapus karena laporan: ${r.reason}. $note")
            reporters.distinct().forEach {
                notify(it, "Laporan ditindaklanjuti", "Jasa \"${r.serviceTitle}\" yang kamu laporkan sudah dihapus. Terima kasih.")
            }
        }
    }

    private suspend fun notify(to: String, title: String, body: String) =
        AppContainer.notificationRepository.send(to, AppContainer.authRepository.currentUid, title, body.take(300))

    private fun submit(success: String, block: suspend () -> Unit) {
        _state.update { it.copy(isSubmitting = true, error = null, confirmRemove = false) }
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _state.update { it.copy(isSubmitting = false, selected = null, message = success) } }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal: ${e.message}") } }
        }
    }
}
