package com.aibot.serabutin.feature.services

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.data.repository.ServiceInput
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ daftar jasa aktif (tab Cari)

data class ServiceListState(
    val all: List<Service>? = null,
    val query: String = "",
    val category: String? = null,
    val error: String? = null,
) {
    val filtered: List<Service>? get() = all?.filter { s ->
        (category == null || s.category == category) &&
            (query.isBlank() || listOf(s.title, s.description, s.category, s.area, s.ownerName)
                .any { it.contains(query.trim(), ignoreCase = true) })
    }
}

class ServiceListViewModel : ViewModel() {
    val config = AppConfig()
    private val _state = MutableStateFlow(ServiceListState())
    val state: StateFlow<ServiceListState> = _state

    init {
        viewModelScope.launch {
            AppContainer.serviceRepository.observeActive()
                .catch { e -> _state.update { it.copy(all = emptyList(), error = "Gagal memuat jasa: ${e.message}") } }
                .collect { list -> _state.update { it.copy(all = list, error = null) } }
        }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setCategory(c: String?) = _state.update { it.copy(category = c) }
}

// ------------------------------------------------------------------ jasa saya

data class MyServicesState(val list: List<Service>? = null, val busyId: String? = null, val error: String? = null)

class MyServicesViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(MyServicesState())
    val state: StateFlow<MyServicesState> = _state

    init {
        val u = uid
        if (u == null) _state.update { it.copy(list = emptyList()) } else viewModelScope.launch {
            AppContainer.serviceRepository.observeMine(u)
                .catch { e -> _state.update { it.copy(list = emptyList(), error = "Gagal memuat: ${e.message}") } }
                .collect { list -> _state.update { it.copy(list = list) } }
        }
    }

    fun setActive(s: Service, active: Boolean) = run(s.id) { AppContainer.serviceRepository.setActive(s.id, active) }
    fun delete(s: Service) = run(s.id) { AppContainer.serviceRepository.delete(s.id) }
    fun dismissError() = _state.update { it.copy(error = null) }

    private fun run(id: String, block: suspend () -> Unit) {
        _state.update { it.copy(busyId = id, error = null) }
        viewModelScope.launch {
            runCatching { block() }
                .onFailure { e -> _state.update { it.copy(error = PostTaskViewModel.friendly(e)) } }
            _state.update { it.copy(busyId = null) }
        }
    }
}

// ------------------------------------------------------------------ formulir tawarkan / ubah jasa

data class ServiceFormState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val type: TaskType = TaskType.ONLINE,
    val priceInput: String = "",
    val area: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
) {
    val price: Long get() = priceInput.toLongOrNull() ?: 0L
}

class ServiceFormViewModel(savedState: SavedStateHandle) : ViewModel() {
    val config = AppConfig()
    private val serviceId: String? = savedState.get<String>("serviceId")?.takeIf { it.isNotBlank() }
    private val uid = AppContainer.authRepository.currentUid
    private var me: User? = null
    private val _state = MutableStateFlow(ServiceFormState(isEdit = serviceId != null, isLoading = serviceId != null))
    val state: StateFlow<ServiceFormState> = _state

    init {
        viewModelScope.launch {
            me = uid?.let { runCatching { AppContainer.userRepository.getUser(it) }.getOrNull() }
            if (serviceId == null) {
                _state.update { it.copy(area = me?.city.orEmpty()) }
            } else {
                val s = runCatching { AppContainer.serviceRepository.get(serviceId) }.getOrNull()
                _state.update {
                    if (s == null) it.copy(isLoading = false, error = "Jasa tidak ditemukan")
                    else it.copy(
                        isLoading = false, title = s.title, description = s.description, category = s.category,
                        type = s.type, priceInput = s.priceFrom.toString(), area = s.area,
                    )
                }
            }
        }
    }

    fun onTitle(v: String) = _state.update { it.copy(title = v.take(80), error = null) }
    fun onDescription(v: String) = _state.update { it.copy(description = v.take(1000), error = null) }
    fun onCategory(v: String) = _state.update { it.copy(category = v, error = null) }
    fun onType(v: TaskType) = _state.update { it.copy(type = v, error = null) }
    fun onPrice(v: String) = _state.update { it.copy(priceInput = v.filter(Char::isDigit).take(8), error = null) }
    fun onArea(v: String) = _state.update { it.copy(area = v.take(80), error = null) }

    /** Hal pertama yang belum lengkap (null = siap disimpan). */
    fun missing(s: ServiceFormState): String? = when {
        s.title.trim().length < 5 -> "Judul jasa minimal 5 huruf"
        s.category.isBlank() -> "Pilih kategori"
        s.description.trim().length < 20 -> "Deskripsi minimal 20 huruf"
        s.price < PostTaskViewModel.MIN_PAY -> "Harga minimal Rp10.000"
        s.price > PostTaskViewModel.MAX_PAY -> "Harga maksimal Rp5.000.000"
        s.type == TaskType.ONSITE && s.area.trim().length < 3 -> "Isi area layanan"
        else -> null
    }

    fun save() {
        val s = _state.value
        val error = when {
            s.title.trim().length < 5 -> "Judul jasa minimal 5 huruf"
            s.category.isBlank() -> "Pilih kategori"
            s.description.trim().length < 20 -> "Deskripsi minimal 20 huruf supaya pemesan paham jasamu"
            s.price < PostTaskViewModel.MIN_PAY -> "Harga minimal Rp10.000"
            s.price > PostTaskViewModel.MAX_PAY -> "Harga maksimal Rp5.000.000"
            s.type == TaskType.ONSITE && s.area.trim().length < 3 -> "Isi area layanan, misalnya kota atau kecamatan"
            else -> null
        }
        if (error != null) { _state.update { it.copy(error = error) }; return }
        val owner = me ?: run { _state.update { it.copy(error = "Profil belum termuat, coba lagi") }; return }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val input = ServiceInput(s.title.trim(), s.description.trim(), s.category, s.type, s.price, s.area.trim())
            runCatching { AppContainer.serviceRepository.save(serviceId, input, owner) }
                .onSuccess { _state.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e -> _state.update { it.copy(isSaving = false, error = PostTaskViewModel.friendly(e)) } }
        }
    }
}

// ------------------------------------------------------------------ detail jasa

data class ServiceDetailState(
    val service: Service? = null,
    val owner: User? = null,
    val isLoading: Boolean = true,
    val isMine: Boolean = false,
)

class ServiceDetailViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val serviceId: String = savedState.get<String>("serviceId").orEmpty()
    private val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(ServiceDetailState())
    val state: StateFlow<ServiceDetailState> = _state

    init {
        viewModelScope.launch {
            AppContainer.serviceRepository.observe(serviceId).collect { s ->
                _state.update { it.copy(service = s, isLoading = false, isMine = s != null && s.ownerId == uid) }
                if (s != null && _state.value.owner == null) {
                    val owner = runCatching { AppContainer.userRepository.getUser(s.ownerId) }.getOrNull()
                    _state.update { it.copy(owner = owner) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ pesanan jasa

/** Satu pesanan jasa: tugas yang dibuat dari "Pesan jasa". [incoming] = masuk ke jasa milik saya. */
data class ServiceOrder(val task: com.aibot.serabutin.domain.model.Task, val incoming: Boolean)

data class ServiceOrdersState(
    val mine: List<com.aibot.serabutin.domain.model.Task>? = null,
    val incoming: List<com.aibot.serabutin.domain.model.Task>? = null,
    val error: String? = null,
) {
    val orders: List<ServiceOrder>? get() {
        val m = mine ?: return null
        val i = incoming ?: return null
        return (m.map { ServiceOrder(it, false) } + i.map { ServiceOrder(it, true) })
            .sortedByDescending { it.task.createdAt }
    }
}

class ServiceOrdersViewModel : ViewModel() {
    val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(ServiceOrdersState())
    val state: StateFlow<ServiceOrdersState> = _state

    init {
        val u = uid
        if (u == null) _state.update { it.copy(mine = emptyList(), incoming = emptyList()) } else {
            viewModelScope.launch {
                AppContainer.taskRepository.observePostedBy(u)
                    .catch { e -> _state.update { it.copy(mine = emptyList(), error = "Gagal memuat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(mine = list.filter { t -> t.serviceId != null }) } }
            }
            viewModelScope.launch {
                AppContainer.taskRepository.observeServiceOrdersFor(u)
                    .catch { e -> _state.update { it.copy(incoming = emptyList(), error = "Gagal memuat pesanan masuk: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(incoming = list) } }
            }
        }
    }
}
