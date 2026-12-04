package com.aibot.serabutin.feature.safemode

import android.location.Location
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.core.location.distanceMeters
import com.aibot.serabutin.data.repository.EmergencyContact
import com.aibot.serabutin.data.repository.SafeSession
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SafeModeUiState(
    val task: Task? = null,
    val session: SafeSession? = null,
    val contact: EmergencyContact? = null,
    val isChecking: Boolean = false,
    val lastDistanceM: Int? = null,      // jarak percobaan check-in terakhir yang gagal
    val error: String? = null,
)

/** S-11 Mode Aman: check-in dalam radius, timer, checklist, kontak darurat. */
class SafeModeViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    val taskId: String = checkNotNull(savedStateHandle["taskId"])
    private val uid = AppContainer.authRepository.currentUid
    private val repo = AppContainer.safeSessionRepository
    val config = AppConfig()

    private val _state = MutableStateFlow(SafeModeUiState())
    val state: StateFlow<SafeModeUiState> = _state

    init {
        viewModelScope.launch {
            AppContainer.taskRepository.observeTask(taskId).collect { t ->
                _state.update { it.copy(task = t) }
                val workerId = t?.workerId
                if (t != null && workerId != null && workerId == uid && _state.value.session == null) {
                    runCatching { repo.ensureCreated(taskId, workerId, t.posterId) }
                        .onFailure { e -> _state.update { it.copy(error = "Gagal menyiapkan Mode Aman: ${e.message}") } }
                }
            }
        }
        viewModelScope.launch {
            repo.observe(taskId).collect { s -> _state.update { it.copy(session = s) } }
        }
        uid?.let { u ->
            viewModelScope.launch {
                val c = runCatching { repo.getEmergencyContact(u) }.getOrNull()
                _state.update { it.copy(contact = c) }
            }
        }
    }

    fun onCheckingStarted() = _state.update { it.copy(isChecking = true, error = null) }

    /** Dipanggil layar setelah mendapat lokasi HP (atau null kalau gagal). */
    fun onLocation(loc: Location?) {
        val target = _state.value.task?.location
        when {
            loc == null -> _state.update { it.copy(isChecking = false, error = "Lokasi belum didapat. Nyalakan GPS, cari tempat terbuka, lalu coba lagi.") }
            target == null -> _state.update { it.copy(isChecking = false, error = "Tugas ini tidak punya titik lokasi.") }
            else -> {
                val raw = distanceMeters(loc.latitude, loc.longitude, target.lat, target.lng)
                // Toleransi akurasi GPS, maksimal 50 m (sesuai desain teknis)
                val effective = max(0.0, raw - min(loc.accuracy.toDouble(), 50.0))
                if (effective > config.checkInRadiusM) {
                    _state.update { it.copy(isChecking = false, lastDistanceM = raw.roundToInt(), error = null) }
                    return
                }
                viewModelScope.launch {
                    runCatching { repo.checkIn(taskId, loc.latitude, loc.longitude, loc.accuracy.toDouble(), effective) }
                        .onSuccess { _state.update { it.copy(isChecking = false, lastDistanceM = null) } }
                        .onFailure { e -> _state.update { it.copy(isChecking = false, error = "Check-in gagal: ${e.message}") } }
                }
            }
        }
    }

    fun onPermissionDenied() = _state.update {
        it.copy(isChecking = false, error = "Izin lokasi ditolak. Check-in butuh lokasi. Buka Pengaturan > Aplikasi > Serabutin > Izin untuk mengaktifkannya.")
    }

    fun logEmergency(loc: Location?) {
        viewModelScope.launch { runCatching { repo.logEmergency(taskId, loc?.latitude, loc?.longitude) } }
    }
}
