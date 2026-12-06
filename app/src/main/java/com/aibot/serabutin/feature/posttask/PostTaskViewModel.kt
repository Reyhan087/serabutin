package com.aibot.serabutin.feature.posttask

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.data.repository.InsufficientBalanceException
import com.aibot.serabutin.data.repository.NewTask
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.GeoPoint
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.User
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PostTaskViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private var me: User? = null
    /** Diisi kalau tugas ini dibuat dari tombol "Pesan jasa". */
    private val serviceId: String? = savedState.get<String>("serviceId")?.takeIf { it.isNotBlank() }
    private var service: Service? = null
    /** Indeks paket aktif yang dipilih di detail jasa. */
    private val packageIndex: Int = savedState.get<Int>("pkg") ?: 0
    /** Diisi kalau tugas ini dibuat dari penawaran custom yang disetujui. */
    private val offerId: String? = savedState.get<String>("offerId")?.takeIf { it.isNotBlank() }
    val config = AppConfig()

    private val _state = MutableStateFlow(PostTaskUiState(feePercent = config.serviceFeePercent))
    val state: StateFlow<PostTaskUiState> = _state

    init {
        val u = uid
        if (u != null) {
            viewModelScope.launch {
                me = runCatching { AppContainer.userRepository.getUser(u) }.getOrNull()
                _state.update { it.copy(myLevel = me?.level ?: 1) }
            }
            serviceId?.let { id ->
                viewModelScope.launch {
                    val sv = runCatching { AppContainer.serviceRepository.get(id) }.getOrNull() ?: return@launch
                    service = sv
                    // Penawaran custom: isi dari brief + harga final yang sudah disetujui.
                    if (offerId != null) {
                        val offer = runCatching { AppContainer.offerRepository.get(offerId) }.getOrNull()
                        if (offer?.price != null && offer.requesterId == u) {
                            val desc = buildString {
                                append("Memesan jasa \"${sv.title}\" dengan penawaran custom.\n\n")
                                append(offer.brief)
                                if (offer.estimate.isNotBlank()) append("\n\nEstimasi pengerjaan: ${offer.estimate}")
                                if (offer.quoteNote.isNotBlank()) append("\nCatatan penyedia jasa: ${offer.quoteNote}")
                            }
                            _state.update {
                                it.copy(
                                    title = "${sv.title} (custom)".take(80),
                                    description = desc.take(1000),
                                    category = sv.category,
                                    type = sv.type,
                                    payInput = offer.price.toString(),
                                    payLocked = true,
                                    address = if (sv.type == TaskType.ONSITE) sv.area else it.address,
                                    serviceTitle = sv.title,
                                    serviceOwnerName = sv.ownerName,
                                    packageName = "custom",
                                )
                            }
                            return@launch
                        }
                    }
                    // Isi formulir dari paket yang dipilih; pemesan tetap bisa mengubahnya.
                    val pkg = sv.activePackages.getOrNull(packageIndex) ?: sv.activePackages.firstOrNull()
                    val desc = if (pkg == null) sv.description else buildString {
                        append("Memesan paket ${pkg.name} dari jasa \"${sv.title}\".")
                        if (pkg.description.isNotBlank()) append("\n${pkg.description}")
                        if (pkg.includes.isNotEmpty()) append("\nTermasuk: ${pkg.includes.joinToString(", ")}")
                        if (pkg.estimate.isNotBlank()) append("\nEstimasi pengerjaan: ${pkg.estimate}")
                        pkg.revisions?.let { append("\nRevisi: $it kali") }
                    }
                    _state.update {
                        it.copy(
                            title = (if (pkg == null) sv.title else "${sv.title} (${pkg.name})").take(80),
                            description = desc.take(1000),
                            category = sv.category,
                            type = sv.type,
                            payInput = (pkg?.price ?: sv.priceFrom).toString(),
                            address = if (sv.type == TaskType.ONSITE) sv.area else it.address,
                            serviceTitle = sv.title,
                            serviceOwnerName = sv.ownerName,
                            packageName = pkg?.name,
                            briefQuestions = sv.briefQuestions,
                            briefAnswers = sv.briefQuestions.map { "" },
                        )
                    }
                }
            }
            viewModelScope.launch {
                AppContainer.walletRepository.observeWallet(u)
                    .catch { }
                    .collect { w -> _state.update { it.copy(available = w.available) } }
            }
        }
    }

    // ---------- input ----------
    fun onTitle(v: String) = _state.update { it.copy(title = v.take(80), error = null) }
    fun onDescription(v: String) = _state.update { it.copy(description = v.take(1000), error = null) }
    fun onCategory(v: String) = _state.update { it.copy(category = v, error = null) }
    fun onType(v: TaskType) = _state.update { it.copy(type = v, error = null) }
    fun onAddress(v: String) = _state.update { it.copy(address = v.take(200), error = null) }
    fun onPay(v: String) = _state.update { if (it.payLocked) it else it.copy(payInput = v.filter(Char::isDigit).take(8), error = null) }
    fun onStartAt(millis: Long) = _state.update { it.copy(startAt = millis, error = null) }
    fun onDuration(min: Int) = _state.update { it.copy(durationMin = min, error = null) }
    fun onBriefAnswer(index: Int, v: String) = _state.update { s ->
        s.copy(briefAnswers = s.briefAnswers.mapIndexed { i, a -> if (i == index) v.take(300) else a }, error = null)
    }
    fun onAgree(v: Boolean) = _state.update { it.copy(agreed = v, error = null) }
    fun addPhotos(uris: List<Uri>) = _state.update { it.copy(photos = (it.photos + uris).distinct().take(MAX_PHOTOS), error = null) }
    fun removePhoto(uri: Uri) = _state.update { it.copy(photos = it.photos - uri) }

    /** Hal pertama yang belum lengkap (null = siap terbit). Dipakai untuk menonaktifkan tombol. */
    fun missing(s: PostTaskUiState): String? =
        (0..2).firstNotNullOfOrNull { validate(s.copy(step = it)) }
            ?: s.briefAnswers.indexOfFirst { it.trim().length < 2 }.takeIf { it >= 0 }?.let { "Jawab pertanyaan brief ke-${it + 1}" }
            ?: if (!s.agreed) "Centang persetujuan di bagian bawah" else null

    /** Formulir satu halaman: cek semua bagian, lalu terbitkan. */
    fun submit() {
        val error = missing(_state.value)
        if (error != null) { _state.update { it.copy(error = error) }; return }
        publish()
    }

    fun onLocating() = _state.update { it.copy(isLocating = true, error = null) }
    fun onLocation(lat: Double?, lng: Double?) = _state.update {
        if (lat == null || lng == null) it.copy(isLocating = false, error = "Lokasi belum didapat. Nyalakan GPS lalu coba lagi.")
        else it.copy(isLocating = false, location = GeoPoint(lat, lng))
    }
    fun onLocationDenied() = _state.update { it.copy(isLocating = false, error = "Izin lokasi ditolak. Lokasi wajib untuk tugas tatap muka.") }

    // ---------- navigasi langkah ----------
    fun next() {
        val s = _state.value
        val error = validate(s)
        if (error != null) { _state.update { it.copy(error = error) }; return }
        _state.update { it.copy(step = (it.step + 1).coerceAtMost(LAST_STEP), error = null) }
    }

    fun back(): Boolean {
        if (_state.value.step == 0) return false
        _state.update { it.copy(step = it.step - 1, error = null) }
        return true
    }

    private fun validate(s: PostTaskUiState): String? = when (s.step) {
        0 -> when {
            s.title.trim().length < 5 -> "Judul minimal 5 huruf"
            s.description.trim().length < 20 -> "Deskripsi minimal 20 huruf supaya penggarap paham tugasnya"
            s.category.isBlank() -> "Pilih kategori"
            else -> null
        }
        1 -> when {
            s.type == TaskType.ONSITE && s.myLevel < config.faceToFaceMinLevel ->
                "Tugas tatap muka hanya untuk akun Level ${config.faceToFaceMinLevel} (terverifikasi). Pilih Online dulu."
            s.type == TaskType.ONSITE && s.address.trim().length < 5 -> "Isi alamat atau patokan lokasi"
            s.type == TaskType.ONSITE && s.location == null -> "Ambil titik lokasi dengan tombol \"Pakai lokasi saya\""
            else -> null
        }
        2 -> when {
            s.pay < MIN_PAY -> "Bayaran minimal ${formatRupiah(MIN_PAY)}"
            s.pay > MAX_PAY -> "Bayaran maksimal ${formatRupiah(MAX_PAY)}"
            s.startAt == null -> "Pilih tanggal dan jam mulai"
            (s.startAt ?: 0L) < System.currentTimeMillis() -> "Waktu mulai sudah lewat"
            else -> null
        }
        else -> null
    }

    // ---------- terbitkan ----------
    fun publish() {
        val s = _state.value
        val u = uid ?: return
        val poster = me ?: run { _state.update { it.copy(error = "Profil belum termuat, coba lagi") }; return }
        if ((s.available ?: 0L) < s.pay) {
            _state.update { it.copy(error = "Saldo kurang ${formatRupiah(s.pay - (s.available ?: 0L))}. Top-up dulu di Dompet.") }
            return
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            // Unggah foto dulu (kalau ada); gagal unggah = batal terbit, formulir tetap utuh.
            val urls = mutableListOf<String>()
            for ((i, uri) in s.photos.withIndex()) {
                _state.update { it.copy(progress = "Mengunggah foto ${i + 1} dari ${s.photos.size}...") }
                val url = runCatching { AppContainer.cloudinaryUploader.upload(uri, "serabutin/tasks/$u") }.getOrElse { e ->
                    _state.update { it.copy(isSubmitting = false, progress = null, error = "Foto gagal diunggah: ${e.message}") }
                    return@launch
                }
                urls += url
            }
            _state.update { it.copy(progress = null) }
            // Jawaban form brief ditempel di deskripsi supaya penggarap langsung membacanya.
            val brief = s.briefQuestions.zip(s.briefAnswers).joinToString("\n\n") { (q, a) -> "$q\n- ${a.trim()}" }
            val input = NewTask(
                title = s.title.trim(),
                description = if (brief.isEmpty()) s.description.trim() else "${s.description.trim()}\n\nJawaban brief:\n$brief",
                category = s.category,
                type = s.type,
                pay = s.pay,
                startAt = s.startAt ?: System.currentTimeMillis(),
                durationMin = s.durationMin,
                location = if (s.type == TaskType.ONSITE) s.location else null,
                address = if (s.type == TaskType.ONSITE) s.address.trim() else null,
                photoUrls = urls,
                serviceId = service?.id,
                serviceOwnerId = service?.ownerId,
            )
            val repo = AppContainer.taskRepository
            val taskId = runCatching { repo.createDraft(input, poster) }.getOrElse { e ->
                _state.update { it.copy(isSubmitting = false, error = friendly(e)) }
                return@launch
            }
            runCatching { repo.publish(taskId, u) }
                .onSuccess {
                    // Penawaran custom: tandai disetujui dan tautkan ke tugas ini.
                    offerId?.let { id -> runCatching { AppContainer.offerRepository.markAccepted(id, taskId) } }
                    // Pesan jasa: beri tahu penyedia jasa supaya melamar tugas ini.
                    service?.let { sv ->
                        AppContainer.notificationRepository.send(
                            toUid = sv.ownerId,
                            fromUid = u,
                            title = "Jasamu dipesan",
                            body = "${poster.displayName} memesan \"${sv.title.take(60)}\". Buka tugasnya lalu lamar supaya bisa dipilih.",
                            taskId = taskId,
                        )
                    }
                    _state.update { it.copy(isSubmitting = false, posted = true) }
                }
                .onFailure { e ->
                    // Draf tetap tersimpan, bisa diterbitkan lagi dari Tugas Saya
                    _state.update { it.copy(isSubmitting = false, savedAsDraft = true, error = friendly(e)) }
                }
        }
    }

    companion object {
        const val LAST_STEP = 3
        const val MIN_PAY = 10_000L
        const val MAX_PHOTOS = 5
        const val MAX_PAY = 5_000_000L
        val DURATIONS = listOf(30, 60, 120, 180, 240, 480)

        /** Pesan error yang bisa dibaca pengguna. */
        fun friendly(e: Throwable): String {
            var c: Throwable? = e
            while (c != null) {
                if (c is InsufficientBalanceException) return "Saldo kurang ${formatRupiah(c.shortBy)}. Top-up dulu di Dompet."
                if (c is FirebaseFirestoreException && c.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                    return "Ditolak server. Pastikan Security Rules terbaru sudah di-publish."
                if (c is IllegalStateException && c.message != null) return c.message!!
                c = c.cause
            }
            return "Gagal: ${e.message}"
        }
    }
}
