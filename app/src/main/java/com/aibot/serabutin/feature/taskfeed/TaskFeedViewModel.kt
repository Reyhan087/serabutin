package com.aibot.serabutin.feature.taskfeed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TaskFeedUiState(
    val tasks: List<Task>? = null,          // null = memuat
    val category: String? = null,          // null = semua
    val type: TaskType? = null,            // null = semua
    val error: String? = null,
)

/** S-06 Beranda Tugas: 50 tugas Terbuka terbaru, filter di HP, tugas milik sendiri disembunyikan. */
class TaskFeedViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    val config = AppConfig()

    private val filter = MutableStateFlow<Pair<String?, TaskType?>>(null to null)
    private val error = MutableStateFlow<String?>(null)

    private val source = AppContainer.taskRepository.observeOpenTasks()
        .catch { e -> error.value = "Gagal memuat tugas: ${e.message}"; emit(emptyList()) }

    val state: StateFlow<TaskFeedUiState> = combine(source, filter, error) { all, (cat, type), err ->
        TaskFeedUiState(
            tasks = all.filter { t ->
                t.posterId != uid &&
                    (cat == null || t.category == cat) &&
                    (type == null || t.type == type)
            },
            category = cat,
            type = type,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskFeedUiState())

    fun setCategory(c: String?) { filter.value = c to filter.value.second }
    fun setType(t: TaskType?) { filter.value = filter.value.first to t }
}
