package com.aibot.serabutin.feature.services

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.EmptyState
import com.aibot.serabutin.core.designsystem.FormTopBar
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.TipCard
import com.aibot.serabutin.core.designsystem.pressClickable
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.core.util.timeAgo
import com.aibot.serabutin.domain.model.Offer
import com.aibot.serabutin.domain.model.OfferStatus
import com.aibot.serabutin.ui.theme.Sky50
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusMuted
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress

private val OfferCardShape = RoundedCornerShape(16.dp)

@Composable
private fun WhiteCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = OfferCardShape,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() } }
}

/** Kartu ringkas jasa yang diminta penawarannya. */
@Composable
private fun ServiceBox(title: String, ownerName: String) {
    WhiteCard {
        Text("JASA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("oleh $ownerName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ================================================================ minta penawaran

/** Minta penawaran custom: pemesan menulis brief, penyedia jasa membalas dengan harga final. */
@Composable
fun RequestOfferScreen(onBack: () -> Unit, onSent: () -> Unit, vm: RequestOfferViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.sent) {
        if (state.sent) {
            Toast.makeText(context, "Permintaan terkirim. Pantau di Jasa > Penawaran.", Toast.LENGTH_SHORT).show()
            onSent()
        }
    }
    val s = state.service

    Column(Modifier.fillMaxSize()) {
        FormTopBar("Minta penawaran", onBack)
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            s == null -> Text("Jasa ini tidak tersedia lagi.", modifier = Modifier.padding(ScreenPadding))
            else -> {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ServiceBox(s.title, s.ownerName)
                    WhiteCard {
                        Text("Brief kebutuhan", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Jelaskan kebutuhanmu supaya penyedia jasa bisa memberi harga yang pas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = state.brief,
                            onValueChange = vm::onBrief,
                            placeholder = { Text("Contoh: kelola 3 toko di 2 marketplace, sekitar 200 produk, mulai minggu depan.") },
                            minLines = 4,
                            enabled = !state.isSending,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                        Text(
                            "${state.brief.length}/$OFFER_BRIEF_MAX",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TipCard(
                        Icons.Outlined.Shield,
                        "Transaksi aman",
                        "Penyedia jasa akan mengirim harga final dan estimasi. Kamu baru membayar setelah setuju dan memesan, " +
                            "dan bayaran ditahan aman sampai kamu menyetujui hasilnya.",
                    )
                    state.error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = ScreenPadding))
                    }
                }
                Button(
                    onClick = vm::send,
                    enabled = !state.isSending,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp).height(48.dp),
                ) { Text(if (state.isSending) "Mengirim…" else "Kirim permintaan") }
            }
        }
    }
}

// ================================================================ daftar penawaran (tab di halaman Jasa)

@Composable
internal fun OffersList(onOpenOffer: (String) -> Unit, onFindServices: () -> Unit, vm: OffersViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val list = state.all
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = ScreenPadding)) } }
        when {
            list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            list.isEmpty() -> item {
                EmptyState(
                    Icons.Outlined.RequestQuote,
                    "Belum ada penawaran",
                    "Permintaan penawaran custom yang kamu kirim atau yang masuk ke jasamu bakal muncul di sini.",
                    actionIcon = Icons.Outlined.Search,
                    actionLabel = "Cari jasa",
                    onAction = onFindServices,
                )
            }
            else -> items(list, key = { it.id }) { o -> OfferCard(o, incoming = o.ownerId == vm.uid) { onOpenOffer(o.id) } }
        }
    }
}

@Composable
private fun OfferCard(o: Offer, incoming: Boolean, onClick: () -> Unit) {
    Surface(
        shape = OfferCardShape,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).pressClickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (incoming) "Masuk dari ${o.requesterName.ifBlank { "pemesan" }}" else "Kamu minta ke ${o.ownerName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                OfferStatusChip(o.status)
            }
            Text(o.serviceTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(o.brief, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                (o.price?.let { "${formatRupiah(it)} · " } ?: "") + timeAgo(o.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OfferStatusChip(status: OfferStatus) {
    val color = when (status) {
        OfferStatus.REQUESTED -> StatusProgress
        OfferStatus.QUOTED -> MaterialTheme.colorScheme.primary
        OfferStatus.ACCEPTED -> StatusDone
        OfferStatus.DECLINED -> StatusProblem
        OfferStatus.CANCELLED -> StatusMuted
    }
    Text(
        status.label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.10f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

// ================================================================ detail penawaran

/**
 * Detail penawaran.
 * - Penyedia jasa (REQUESTED): isi harga final + estimasi + catatan, lalu kirim; atau tolak.
 * - Pemesan (QUOTED): lihat harga, lalu "Setujui & pesan" (lanjut ke formulir pesanan dengan harga final) atau tolak.
 */
@Composable
fun OfferDetailScreen(
    onBack: () -> Unit,
    onAccept: (serviceId: String, offerId: String) -> Unit,
    onOpenService: (String) -> Unit,
    vm: OfferDetailViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val o = state.offer

    Column(Modifier.fillMaxSize()) {
        FormTopBar("Penawaran", onBack)
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            o == null -> Text("Penawaran ini tidak ditemukan.", modifier = Modifier.padding(ScreenPadding))
            else -> {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.padding(horizontal = ScreenPadding), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (state.isOwner) "Dari ${o.requesterName.ifBlank { "pemesan" }}" else "Ke ${o.ownerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        OfferStatusChip(o.status)
                    }
                    Box(Modifier.pressClickable { onOpenService(o.serviceId) }) { ServiceBox(o.serviceTitle, o.ownerName) }
                    WhiteCard {
                        Text("Brief kebutuhan", style = MaterialTheme.typography.titleSmall)
                        Text(o.brief, style = MaterialTheme.typography.bodyMedium)
                        Text("Dikirim ${formatDateTime(o.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // ---------- harga dari penyedia ----------
                    if (o.price != null) {
                        Surface(shape = OfferCardShape, color = Sky50, modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Harga final", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(o.price), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                if (o.estimate.isNotBlank()) Text("Estimasi: ${o.estimate}", style = MaterialTheme.typography.bodyMedium)
                                if (o.quoteNote.isNotBlank()) Text(o.quoteNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else if (o.status == OfferStatus.DECLINED && o.quoteNote.isNotBlank()) {
                        WhiteCard {
                            Text("Catatan penyedia jasa", style = MaterialTheme.typography.titleSmall)
                            Text(o.quoteNote, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // ---------- form harga (penyedia jasa) ----------
                    if (state.isOwner && o.status == OfferStatus.REQUESTED) {
                        WhiteCard {
                            Text("Kirim harga final", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Setelah pemesan setuju, harga ini dipakai untuk pesanan dan tidak bisa diubah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = state.priceInput, onValueChange = vm::onPrice,
                                label = { Text("Harga (Rp)") },
                                prefix = { Text("Rp ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                            OutlinedTextField(
                                value = state.estimate, onValueChange = vm::onEstimate,
                                label = { Text("Estimasi pengerjaan") },
                                placeholder = { Text("Contoh: 3 hari kerja") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.note, onValueChange = vm::onNote,
                                label = { Text("Catatan (opsional)") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    val info = when {
                        o.status == OfferStatus.REQUESTED && !state.isOwner -> "Menunggu penyedia jasa mengirim harga."
                        o.status == OfferStatus.QUOTED && state.isOwner -> "Harga sudah dikirim. Menunggu pemesan menyetujui."
                        o.status == OfferStatus.ACCEPTED -> if (state.isOwner) "Pemesan setuju dan sudah memesan. Cek Jasa > Pesanan lalu lamar tugasnya." else "Kamu sudah setuju dan memesan. Pantau di Jasa > Pesanan."
                        o.status == OfferStatus.DECLINED -> "Penyedia jasa menolak permintaan ini."
                        o.status == OfferStatus.CANCELLED -> "Penawaran ini dibatalkan pemesan."
                        else -> null
                    }
                    info?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = ScreenPadding))
                    }
                    state.error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = ScreenPadding))
                    }
                }

                // ---------- tombol aksi ----------
                val rowMod = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp)
                val btn = Modifier.height(48.dp)
                when {
                    state.isOwner && o.status == OfferStatus.REQUESTED -> Row(rowMod, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = vm::askDecline, enabled = !state.isSubmitting, shape = CircleShape, modifier = btn.weight(1f)) { Text("Tolak") }
                        Button(onClick = vm::sendQuote, enabled = !state.isSubmitting, shape = CircleShape, modifier = btn.weight(1f)) {
                            Text(if (state.isSubmitting) "Mengirim…" else "Kirim harga")
                        }
                    }
                    !state.isOwner && o.status == OfferStatus.QUOTED -> Row(rowMod, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = vm::cancel, enabled = !state.isSubmitting, shape = CircleShape, modifier = btn.weight(1f)) { Text("Tolak harga") }
                        Button(onClick = { onAccept(o.serviceId, o.id) }, enabled = !state.isSubmitting, shape = CircleShape, modifier = btn.weight(1f)) {
                            Text("Setujui & pesan")
                        }
                    }
                    !state.isOwner && o.status == OfferStatus.REQUESTED ->
                        OutlinedButton(onClick = vm::cancel, enabled = !state.isSubmitting, shape = CircleShape, modifier = rowMod.then(btn)) {
                            Text("Batalkan permintaan")
                        }
                }
            }
        }
    }

    if (state.showDecline) {
        AlertDialog(
            onDismissRequest = vm::cancelDecline,
            title = { Text("Tolak permintaan?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pemesan akan diberi tahu. Tambahkan alasan singkat kalau perlu.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = state.note, onValueChange = vm::onNote,
                        placeholder = { Text("Contoh: jadwal saya sedang penuh") },
                        minLines = 2, modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = { Button(onClick = vm::decline, shape = CircleShape) { Text("Tolak") } },
            dismissButton = { TextButton(onClick = vm::cancelDecline) { Text("Batal") } },
        )
    }
}
