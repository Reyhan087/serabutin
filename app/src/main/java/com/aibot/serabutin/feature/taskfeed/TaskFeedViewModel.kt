package com.aibot.serabutin.feature.taskfeed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.domain.model.Wallet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Urutan daftar di tab Cari. Label beda untuk tugas (bayaran) dan jasa (harga). */
enum class BrowseSort(val taskLabel: String, val serviceLabel: String) {
    NEWEST("Terbaru", "Terbaru"),
    PRICE_HIGH("Bayaran tertinggi", "Harga termahal"),
    PRICE_LOW("Bayaran terendah", "Harga termurah"),
    SOONEST("Mulai paling cepat", "Terbaru"),
}

data class FeedFilter(
    val query: String = "",
    val category: String? = null,
    val type: TaskType? = null,
    val sort: BrowseSort = BrowseSort.NEWEST,
    /** true = kategori dipilih lewat Filter/Beranda (tampil sebagai chip), false = lewat tab kategori. */
    val categoryFromFilter: Boolean = false,
) {
    val filterCount: Int get() = (if (categoryFromFilter && category != null) 1 else 0) + (if (type != null) 1 else 0)
}

data class TaskFeedUiState(
    val me: User? = null,
    val wallet: Wallet? = null,
    val tasks: List<Task>? = null,           // hasil filter, null = memuat
    val forYou: List<Task> = emptyList(),    // cocok dengan keahlian/kota
    val topWorkers: List<User> = emptyList(),
    val services: List<Service> = emptyList(),   // jasa pilihan di Beranda (bukan milik sendiri)
    val filter: FeedFilter = FeedFilter(),
    val error: String? = null,
) {
    val isFiltering: Boolean get() = filter.query.isNotBlank() || filter.category != null || filter.type != null
}

/** S-06 Beranda: 50 tugas Terbuka terbaru, filter & cari di HP, tugas milik sendiri disembunyikan. */
class TaskFeedViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    val config = AppConfig()

    private val filter = MutableStateFlow(FeedFilter())
    private val error = MutableStateFlow<String?>(null)
    private val topWorkers = MutableStateFlow<List<User>>(emptyList())

    private val me: StateFlow<User?> = (uid?.let { AppContainer.userRepository.observeUser(it) } ?: emptyFlow())
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val wallet: StateFlow<Wallet?> = (uid?.let { AppContainer.walletRepository.observeWallet(it) } ?: emptyFlow())
        .catch { }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val source = AppContainer.taskRepository.observeOpenTasks()
        .catch { e -> error.value = "Gagal memuat tugas: ${e.message}"; emit(emptyList()) }

    private val services = AppContainer.serviceRepository.observeActive()
        .catch { emit(emptyList()) }

    val state: StateFlow<TaskFeedUiState> = combine(
        source, filter, me, wallet,
        combine(error, topWorkers, services) { e, t, s -> Triple(e, t, s) },
    ) { all, f, user, w, (err, top, svc) ->
        val others = all.filter { it.posterId != uid }
        val q = f.query.trim().lowercase()
        TaskFeedUiState(
            me = user,
            wallet = w,
            tasks = others.filter { t ->
                (q.isEmpty() || listOf(t.title, t.category, t.address.orEmpty(), t.posterName, t.description)
                    .any { it.lowercase().contains(q) }) &&
                    (f.category == null || t.category == f.category) &&
                    (f.type == null || t.type == f.type)
            }.let { list ->
                when (f.sort) {
                    BrowseSort.NEWEST -> list.sortedByDescending { it.createdAt }
                    BrowseSort.PRICE_HIGH -> list.sortedByDescending { it.pay }
                    BrowseSort.PRICE_LOW -> list.sortedBy { it.pay }
                    BrowseSort.SOONEST -> list.sortedBy { it.startAt }
                }
            },
            forYou = forYou(others, user),
            topWorkers = top,
            services = svc.filter { it.ownerId != uid }.take(10),
            filter = f,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskFeedUiState())

    init {
        viewModelScope.launch {
            topWorkers.value = runCatching { AppContainer.userRepository.topWorkers() }.getOrDefault(emptyList())
        }
    }

    /**
     * Tugas yang cocok dengan keahlian atau kota pengguna, diurutkan yang paling cocok dulu.
     * Kalau yang cocok kurang dari 5, sisanya diisi tugas dengan bayaran tertinggi
     * supaya bagian ini tidak kosong.
     */
    private fun forYou(tasks: List<Task>, user: User?): List<Task> {
        if (tasks.isEmpty()) return emptyList()
        val skills = user?.skills.orEmpty().map { it.lowercase() }.filter { it.length >= 3 }
        val city = user?.city.orEmpty().lowercase().trim()
        fun score(t: Task): Int {
            val text = (t.title + " " + t.description + " " + t.category).lowercase()
            var s = skills.count { text.contains(it) } * 2
            if (city.isNotEmpty() && t.type == TaskType.ONSITE && t.address.orEmpty().lowercase().contains(city)) s += 1
            return s
        }
        val matched = tasks.map { it to score(it) }.filter { it.second > 0 }
            .sortedByDescending { it.second }.map { it.first }
        val filler = tasks.filter { it !in matched }.sortedByDescending { it.pay }
        return (matched + filler).take(if (matched.size >= 5) 10 else 5)
    }

    fun setQuery(q: String) { filter.value = filter.value.copy(query = q.take(50)) }
    fun toggleCategory(c: String) {
        filter.value = filter.value.copy(category = if (filter.value.category == c) null else c)
    }
    fun setSort(v: BrowseSort) { filter.value = filter.value.copy(sort = v) }
    fun setType(t: TaskType?) { filter.value = filter.value.copy(type = t) }
    fun clearFilter() { filter.value = FeedFilter() }

    /**
     * Terapkan pilihan dari bottom sheet Filter atau kategori Beranda (kata kunci tidak diubah).
     * Kategori dari Filter tampil sebagai chip; kalau Filter tanpa kategori, kategori dari tab tetap dipakai.
     */
    fun applyFilter(category: String?, type: TaskType?) {
        val f = filter.value
        filter.value = when {
            category != null -> f.copy(category = category, categoryFromFilter = true, type = type)
            f.categoryFromFilter -> f.copy(category = null, categoryFromFilter = false, type = type)
            else -> f.copy(type = type)
        }
    }

    /** Pilih kategori dari tab (garis bawah), bukan dari Filter. */
    fun selectTab(category: String?) {
        filter.value = filter.value.copy(category = category, categoryFromFilter = false)
    }
}
