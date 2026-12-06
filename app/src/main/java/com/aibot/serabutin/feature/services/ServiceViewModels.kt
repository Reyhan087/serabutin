package com.aibot.serabutin.feature.services

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.data.repository.ServiceInput
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.ServicePackage
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.feature.posttask.PostTaskViewModel
import com.aibot.serabutin.feature.taskfeed.BrowseSort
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
    val type: TaskType? = null,
    val sort: BrowseSort = BrowseSort.NEWEST,
    val categoryFromFilter: Boolean = false,
    val owners: Map<String, User> = emptyMap(),   // profil penyedia (untuk rating di kartu)
    val error: String? = null,
) {
    val filterCount: Int get() = (if (categoryFromFilter && category != null) 1 else 0) + (if (type != null) 1 else 0)

    val filtered: List<Service>? get() = all?.filter { s ->
        (category == null || s.category == category) &&
            (type == null || s.type == type) &&
            (query.isBlank() || listOf(s.title, s.description, s.category, s.area, s.ownerName)
                .any { it.contains(query.trim(), ignoreCase = true) })
    }?.let { list ->
        when (sort) {
            BrowseSort.PRICE_HIGH -> list.sortedByDescending { it.priceFrom }
            BrowseSort.PRICE_LOW -> list.sortedBy { it.priceFrom }
            else -> list.sortedByDescending { it.createdAt }
        }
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
                .collect { list ->
                    _state.update { it.copy(all = list, error = null) }
                    loadOwners(list.map { it.ownerId })
                }
        }
    }

    private val requested = mutableSetOf<String>()

    /** Ambil profil penyedia sekali per orang (rating + jumlah tugas selesai). */
    private fun loadOwners(ids: List<String>) {
        ids.distinct().filter { it.isNotBlank() && requested.add(it) }.forEach { id ->
            viewModelScope.launch {
                val u = runCatching { AppContainer.userRepository.getUser(id) }.getOrNull() ?: return@launch
                _state.update { it.copy(owners = it.owners + (id to u)) }
            }
        }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setCategory(c: String?) = _state.update { it.copy(category = c, categoryFromFilter = false) }
    fun setSort(v: BrowseSort) = _state.update { it.copy(sort = v) }
    fun applyFilter(c: String?, t: TaskType?) = _state.update {
        when {
            c != null -> it.copy(category = c, categoryFromFilter = true, type = t)
            it.categoryFromFilter -> it.copy(category = null, categoryFromFilter = false, type = t)
            else -> it.copy(type = t)
        }
    }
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

/** Satu paket di formulir (masih berupa teks isian). [key] stabil untuk daftar Compose. */
data class PackageDraft(
    val key: Long,
    val name: String = "",
    val description: String = "",
    val priceInput: String = "",
    val estimate: String = "",
    val revisionsInput: String = "",
    val includes: List<String> = emptyList(),
    val includeInput: String = "",
    val active: Boolean = true,
    val expanded: Boolean = true,
) {
    val price: Long get() = priceInput.toLongOrNull() ?: 0L

    fun toPackage() = ServicePackage(
        name = name.trim(),
        description = description.trim(),
        price = price,
        estimate = estimate.trim(),
        revisions = revisionsInput.toIntOrNull(),
        includes = includes,
        active = active,
    )
}

data class ServiceFormState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val type: TaskType = TaskType.ONLINE,
    val area: String = "",
    val packages: List<PackageDraft> = listOf(PackageDraft(key = 0L, name = "Dasar")),
    val briefQuestions: List<String> = emptyList(),
    val prepNote: String = "",
    val photoUrls: List<String> = emptyList(),   // portofolio yang sudah terunggah
    val photos: List<Uri> = emptyList(),         // portofolio baru (belum diunggah)
    val agreed: Boolean = false,
    val isSaving: Boolean = false,
    val progress: String? = null,
    val saved: Boolean = false,
    val error: String? = null,
) {
    val activeCount: Int get() = packages.count { it.active }
    /** Harga mulai = harga paket aktif termurah (0 kalau belum ada). */
    val priceFrom: Long get() = packages.filter { it.active && it.price > 0 }.minOfOrNull { it.price } ?: 0L
    val photoCount: Int get() = photoUrls.size + photos.size
}

class ServiceFormViewModel(savedState: SavedStateHandle) : ViewModel() {
    val config = AppConfig()
    private val serviceId: String? = savedState.get<String>("serviceId")?.takeIf { it.isNotBlank() }
    private val uid = AppContainer.authRepository.currentUid
    private var me: User? = null
    private var nextKey = 1L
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
                        type = s.type, area = s.area, prepNote = s.prepNote, photoUrls = s.photoUrls,
                        briefQuestions = s.briefQuestions, agreed = true,
                        // Jasa lama (sebelum ada paket) jadi satu paket dengan harga mulainya.
                        packages = s.packages.ifEmpty { listOf(ServicePackage(name = "Dasar", price = s.priceFrom)) }
                            .map { p ->
                                PackageDraft(
                                    key = nextKey++, name = p.name, description = p.description,
                                    priceInput = if (p.price > 0) p.price.toString() else "", estimate = p.estimate,
                                    revisionsInput = p.revisions?.toString().orEmpty(), includes = p.includes,
                                    active = p.active, expanded = false,
                                )
                            },
                    )
                }
            }
        }
    }

    // ---------- isian utama ----------
    fun onTitle(v: String) = _state.update { it.copy(title = v.take(80), error = null) }
    fun onDescription(v: String) = _state.update { it.copy(description = v.take(1000), error = null) }
    fun onCategory(v: String) = _state.update { it.copy(category = v, error = null) }
    fun onType(v: TaskType) = _state.update { it.copy(type = v, error = null) }
    fun onArea(v: String) = _state.update { it.copy(area = v.take(80), error = null) }
    fun onPrepNote(v: String) = _state.update { it.copy(prepNote = v.take(500), error = null) }
    fun onAgree(v: Boolean) = _state.update { it.copy(agreed = v, error = null) }

    // ---------- paket ----------
    private fun editPackage(key: Long, f: (PackageDraft) -> PackageDraft) =
        _state.update { s -> s.copy(packages = s.packages.map { if (it.key == key) f(it) else it }, error = null) }

    fun addPackage() = _state.update { s ->
        if (s.packages.size >= MAX_PACKAGES) s
        else s.copy(packages = s.packages.map { it.copy(expanded = false) } + PackageDraft(key = nextKey++), error = null)
    }
    fun removePackage(key: Long) = _state.update { s ->
        if (s.packages.size <= 1) s else s.copy(packages = s.packages.filterNot { it.key == key })
    }
    fun movePackage(key: Long, up: Boolean) = _state.update { s ->
        val i = s.packages.indexOfFirst { it.key == key }
        val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in s.packages.indices) s
        else s.copy(packages = s.packages.toMutableList().apply { add(j, removeAt(i)) })
    }
    fun toggleExpanded(key: Long) = editPackage(key) { it.copy(expanded = !it.expanded) }
    fun onPackageName(key: Long, v: String) = editPackage(key) { it.copy(name = v.take(40)) }
    fun onPackageDescription(key: Long, v: String) = editPackage(key) { it.copy(description = v.take(300)) }
    fun onPackagePrice(key: Long, v: String) = editPackage(key) { it.copy(priceInput = v.filter(Char::isDigit).take(8)) }
    fun onPackageEstimate(key: Long, v: String) = editPackage(key) { it.copy(estimate = v.take(30)) }
    fun onPackageRevisions(key: Long, v: String) = editPackage(key) { it.copy(revisionsInput = v.filter(Char::isDigit).take(2)) }
    fun onPackageActive(key: Long, v: Boolean) = editPackage(key) { it.copy(active = v) }
    fun onIncludeInput(key: Long, v: String) = editPackage(key) { it.copy(includeInput = v.take(60)) }
    fun addInclude(key: Long) = editPackage(key) {
        val item = it.includeInput.trim()
        if (item.isEmpty() || it.includes.size >= MAX_INCLUDES) it
        else it.copy(includes = it.includes + item, includeInput = "")
    }
    fun removeInclude(key: Long, index: Int) = editPackage(key) {
        it.copy(includes = it.includes.filterIndexed { i, _ -> i != index })
    }

    // ---------- form brief ----------
    fun addQuestion() = _state.update { s ->
        if (s.briefQuestions.size >= MAX_QUESTIONS) s else s.copy(briefQuestions = s.briefQuestions + "")
    }
    fun onQuestion(index: Int, v: String) = _state.update { s ->
        s.copy(briefQuestions = s.briefQuestions.mapIndexed { i, q -> if (i == index) v.take(150) else q }, error = null)
    }
    fun removeQuestion(index: Int) = _state.update { s ->
        s.copy(briefQuestions = s.briefQuestions.filterIndexed { i, _ -> i != index })
    }

    // ---------- portofolio ----------
    fun addPhotos(uris: List<Uri>) = _state.update { s ->
        s.copy(photos = (s.photos + uris).distinct().take(MAX_PHOTOS - s.photoUrls.size), error = null)
    }
    fun removePhoto(uri: Uri) = _state.update { it.copy(photos = it.photos - uri) }
    fun removePhotoUrl(url: String) = _state.update { it.copy(photoUrls = it.photoUrls - url) }

    /** Hal pertama yang belum lengkap (null = siap ditayangkan). */
    fun missing(s: ServiceFormState): String? {
        when {
            s.title.trim().length < 5 -> return "Nama jasa minimal 5 huruf"
            s.description.trim().length < 20 -> return "Deskripsi minimal 20 huruf"
            s.category.isBlank() -> return "Pilih kategori"
        }
        s.packages.forEachIndexed { i, p ->
            val n = "paket ${i + 1}"
            when {
                p.name.trim().length < 3 -> return "Nama $n minimal 3 huruf"
                p.price < PostTaskViewModel.MIN_PAY -> return "Harga $n minimal Rp10.000"
                p.price > PostTaskViewModel.MAX_PAY -> return "Harga $n maksimal Rp5.000.000"
                p.estimate.isBlank() -> return "Isi estimasi pengerjaan $n"
            }
        }
        return when {
            s.activeCount == 0 -> "Tampilkan minimal satu paket"
            s.briefQuestions.any { it.trim().length < 5 } -> "Pertanyaan brief minimal 5 huruf (atau hapus yang kosong)"
            s.type == TaskType.ONSITE && s.area.trim().length < 3 -> "Isi area layanan"
            !s.agreed -> "Centang persetujuan di bagian bawah"
            else -> null
        }
    }

    fun save() {
        val s = _state.value
        val error = missing(s)
        if (error != null) { _state.update { it.copy(error = error) }; return }
        val owner = me ?: run { _state.update { it.copy(error = "Profil belum termuat, coba lagi") }; return }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            // Unggah portofolio baru dulu; gagal = batal simpan, formulir tetap utuh.
            val urls = s.photoUrls.toMutableList()
            for ((i, uri) in s.photos.withIndex()) {
                _state.update { it.copy(progress = "Mengunggah foto ${i + 1} dari ${s.photos.size}...") }
                val url = runCatching { AppContainer.cloudinaryUploader.upload(uri, "serabutin/services/${owner.uid}") }
                    .getOrElse { e ->
                        _state.update { it.copy(isSaving = false, progress = null, error = "Foto gagal diunggah: ${e.message}") }
                        return@launch
                    }
                urls += url
            }
            _state.update { it.copy(progress = null) }
            val input = ServiceInput(
                title = s.title.trim(),
                description = s.description.trim(),
                category = s.category,
                type = s.type,
                priceFrom = s.priceFrom,
                area = s.area.trim(),
                packages = s.packages.map { it.toPackage() },
                briefQuestions = s.briefQuestions.map { it.trim() },
                prepNote = s.prepNote.trim(),
                photoUrls = urls,
            )
            runCatching { AppContainer.serviceRepository.save(serviceId, input, owner) }
                .onSuccess { _state.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e -> _state.update { it.copy(isSaving = false, error = PostTaskViewModel.friendly(e)) } }
        }
    }

    companion object {
        const val MAX_PACKAGES = 5
        const val MAX_INCLUDES = 10
        const val MAX_QUESTIONS = 5
        const val MAX_PHOTOS = 5
    }
}

// ------------------------------------------------------------------ detail jasa

data class ServiceDetailState(
    val service: Service? = null,
    val owner: User? = null,
    val isLoading: Boolean = true,
    val isMine: Boolean = false,
    // ---------- laporan ----------
    val showReport: Boolean = false,
    val reportReason: String? = null,
    val reportDetail: String = "",
    val isReporting: Boolean = false,
    val reportError: String? = null,
    val hasReported: Boolean = false,
    /** Pesan singkat setelah laporan terkirim (ditampilkan sekali). */
    val reportMessage: String? = null,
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
        if (uid != null) {
            viewModelScope.launch {
                val done = AppContainer.reportRepository.hasReported(serviceId, uid)
                _state.update { it.copy(hasReported = done) }
            }
        }
    }

    fun openReport() = _state.update {
        if (it.hasReported) it.copy(reportMessage = "Kamu sudah melaporkan jasa ini. Admin sedang meninjaunya.")
        else it.copy(showReport = true, reportReason = null, reportDetail = "", reportError = null)
    }
    fun closeReport() = _state.update { if (it.isReporting) it else it.copy(showReport = false) }
    fun onReportReason(r: String) = _state.update { it.copy(reportReason = r, reportError = null) }
    fun onReportDetail(v: String) = _state.update { it.copy(reportDetail = v.take(500)) }
    fun reportMessageShown() = _state.update { it.copy(reportMessage = null) }

    fun sendReport() {
        val st = _state.value
        val service = st.service ?: return
        val me = uid ?: return
        val reason = st.reportReason ?: run { _state.update { it.copy(reportError = "Pilih alasan dulu") }; return }
        _state.update { it.copy(isReporting = true, reportError = null) }
        viewModelScope.launch {
            runCatching {
                val name = AppContainer.userRepository.getUser(me)?.displayName.orEmpty()
                AppContainer.reportRepository.report(service, me, name, reason, st.reportDetail.trim())
            }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isReporting = false, showReport = false, hasReported = true,
                            reportMessage = "Laporan terkirim. Terima kasih, admin akan meninjaunya.",
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(isReporting = false, reportError = "Gagal mengirim: ${e.message}") } }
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
