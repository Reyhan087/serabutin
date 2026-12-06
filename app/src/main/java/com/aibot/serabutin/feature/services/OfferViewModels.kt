package com.aibot.serabutin.feature.services

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.Offer
import com.aibot.serabutin.domain.model.OfferStatus
import com.aibot.serabutin.domain.model.Service
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val OFFER_BRIEF_MIN = 10
const val OFFER_BRIEF_MAX = 500

// ------------------------------------------------------------------ minta penawaran

data class RequestOfferState(
    val service: Service? = null,
    val isLoading: Boolean = true,
    val brief: String = "",
    val isSending: Boolean = false,
    val error: String? = null,
    val sent: Boolean = false,
)

/** Pemesan menulis brief kebutuhan, lalu mengirimnya ke penyedia jasa. */
class RequestOfferViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val serviceId: String = savedState.get<String>("serviceId").orEmpty()
    private val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(RequestOfferState())
    val state: StateFlow<RequestOfferState> = _state

    init {
        viewModelScope.launch {
            val s = runCatching { AppContainer.serviceRepository.get(serviceId) }.getOrNull()
            _state.update { it.copy(service = s, isLoading = false) }
        }
    }

    fun onBrief(v: String) = _state.update { it.copy(brief = v.take(OFFER_BRIEF_MAX), error = null) }

    fun send() {
        val st = _state.value
        val service = st.service ?: return
        val me = uid ?: return
        val brief = st.brief.trim()
        if (brief.length < OFFER_BRIEF_MIN) {
            _state.update { it.copy(error = "Ceritakan kebutuhanmu minimal $OFFER_BRIEF_MIN karakter") }
            return
        }
        _state.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val name = AppContainer.userRepository.getUser(me)?.displayName.orEmpty()
                AppContainer.offerRepository.request(service, me, name, brief)
                AppContainer.notificationRepository.send(
                    service.ownerId, me, "Permintaan penawaran",
                    "${name.ifBlank { "Seseorang" }} minta penawaran custom untuk \"${service.title.take(60)}\". Buka Aktivitas > Jasa > Penawaran.",
                )
            }
                .onSuccess { _state.update { it.copy(isSending = false, sent = true) } }
                .onFailure { e -> _state.update { it.copy(isSending = false, error = "Gagal mengirim: ${e.message}") } }
        }
    }
}

// ------------------------------------------------------------------ daftar penawaran

data class OffersState(
    val requested: List<Offer>? = null,
    val incoming: List<Offer>? = null,
    val error: String? = null,
) {
    /** Semua penawaran (masuk dan yang saya minta), terbaru di atas; null saat memuat. */
    val all: List<Offer>? get() {
        val r = requested ?: return null
        val i = incoming ?: return null
        return (r + i).sortedByDescending { it.updatedAt }
    }
}

class OffersViewModel : ViewModel() {
    val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(OffersState())
    val state: StateFlow<OffersState> = _state

    init {
        val u = uid
        if (u == null) {
            _state.value = OffersState(emptyList(), emptyList())
        } else {
            viewModelScope.launch {
                AppContainer.offerRepository.observeRequested(u)
                    .catch { e -> _state.update { it.copy(requested = emptyList(), error = "Gagal memuat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(requested = list) } }
            }
            viewModelScope.launch {
                AppContainer.offerRepository.observeIncoming(u)
                    .catch { e -> _state.update { it.copy(incoming = emptyList(), error = "Gagal memuat: ${e.message}") } }
                    .collect { list -> _state.update { it.copy(incoming = list) } }
            }
        }
    }
}

// ------------------------------------------------------------------ detail penawaran

data class OfferDetailState(
    val offer: Offer? = null,
    val isLoading: Boolean = true,
    val isOwner: Boolean = false,
    // form harga (penyedia jasa)
    val priceInput: String = "",
    val estimate: String = "",
    val note: String = "",
    val showDecline: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
) {
    val price: Long get() = priceInput.toLongOrNull() ?: 0L
}

/** Detail satu penawaran: penyedia mengirim harga atau menolak; pemesan setuju atau menolak harga. */
class OfferDetailViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val offerId: String = savedState.get<String>("offerId").orEmpty()
    private val uid = AppContainer.authRepository.currentUid
    private val repo = AppContainer.offerRepository
    private val _state = MutableStateFlow(OfferDetailState())
    val state: StateFlow<OfferDetailState> = _state

    init {
        viewModelScope.launch {
            repo.observe(offerId).collect { o ->
                _state.update { it.copy(offer = o, isLoading = false, isOwner = o != null && o.ownerId == uid) }
            }
        }
    }

    fun onPrice(v: String) = _state.update { it.copy(priceInput = v.filter(Char::isDigit).take(8), error = null) }
    fun onEstimate(v: String) = _state.update { it.copy(estimate = v.take(50), error = null) }
    fun onNote(v: String) = _state.update { it.copy(note = v.take(300), error = null) }
    fun askDecline() = _state.update { it.copy(showDecline = true, error = null) }
    fun cancelDecline() = _state.update { it.copy(showDecline = false) }

    /** Penyedia jasa: kirim harga final dan estimasi. */
    fun sendQuote() {
        val st = _state.value
        val o = st.offer ?: return
        when {
            st.price < MIN_PRICE -> { _state.update { it.copy(error = "Harga minimal ${formatRupiah(MIN_PRICE)}") }; return }
            st.price > MAX_PRICE -> { _state.update { it.copy(error = "Harga maksimal ${formatRupiah(MAX_PRICE)}") }; return }
            st.estimate.isBlank() -> { _state.update { it.copy(error = "Isi estimasi pengerjaan") }; return }
        }
        act {
            repo.quote(o.id, st.price, st.estimate.trim(), st.note.trim())
            AppContainer.notificationRepository.send(
                o.requesterId, uid, "Harga penawaran masuk",
                "${o.ownerName} mengirim harga ${formatRupiah(st.price)} untuk \"${o.serviceTitle.take(60)}\". Buka Aktivitas > Jasa > Penawaran untuk menyetujui.",
            )
        }
    }

    /** Penyedia jasa: tolak permintaan. */
    fun decline() {
        val st = _state.value
        val o = st.offer ?: return
        act {
            repo.decline(o.id, st.note.trim())
            AppContainer.notificationRepository.send(
                o.requesterId, uid, "Permintaan penawaran ditolak",
                "${o.ownerName} belum bisa mengerjakan permintaanmu untuk \"${o.serviceTitle.take(60)}\".",
            )
        }
    }

    /** Pemesan: batalkan permintaan atau tolak harga yang dikirim. */
    fun cancel() {
        val o = _state.value.offer ?: return
        act {
            repo.cancel(o.id)
            val what = if (o.status == OfferStatus.QUOTED) "menolak harga penawaranmu" else "membatalkan permintaan penawaran"
            AppContainer.notificationRepository.send(
                o.ownerId, uid, "Penawaran dibatalkan",
                "${o.requesterName.ifBlank { "Pemesan" }} $what untuk \"${o.serviceTitle.take(60)}\".",
            )
        }
    }

    private fun act(block: suspend () -> Unit) {
        _state.update { it.copy(isSubmitting = true, error = null, showDecline = false) }
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _state.update { it.copy(isSubmitting = false) } }
                .onFailure { e -> _state.update { it.copy(isSubmitting = false, error = "Gagal: ${e.message}") } }
        }
    }

    companion object {
        const val MIN_PRICE = 10_000L
        const val MAX_PRICE = 5_000_000L
    }
}
