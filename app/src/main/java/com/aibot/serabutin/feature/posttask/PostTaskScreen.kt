package com.aibot.serabutin.feature.posttask

import android.Manifest
import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.aibot.serabutin.core.designsystem.UriImage
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.AgreementBox
import com.aibot.serabutin.core.designsystem.BottomActionBar
import com.aibot.serabutin.core.designsystem.FieldLabel
import com.aibot.serabutin.core.designsystem.FormSection
import com.aibot.serabutin.core.designsystem.FormTextField
import com.aibot.serabutin.core.designsystem.FormTopBar
import com.aibot.serabutin.core.designsystem.IconChip
import com.aibot.serabutin.core.designsystem.IconChipGroup
import com.aibot.serabutin.core.designsystem.InfoPill
import com.aibot.serabutin.core.designsystem.OptionCard
import com.aibot.serabutin.core.designsystem.OptionCards
import com.aibot.serabutin.core.designsystem.PickerField
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.TipCard
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.core.location.getCurrentLocation
import com.aibot.serabutin.core.location.hasLocationPermission
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.rules.FeeCalculator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** S-16 Pasang Tugas: satu halaman berisi beberapa bagian, tombol "Danai dan terbitkan" menempel di bawah. */
@Composable
fun PostTaskScreen(
    onClose: () -> Unit,
    onPosted: () -> Unit,
    onGoToWallet: () -> Unit,
    onOfferService: () -> Unit = {},
    viewModel: PostTaskViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val vm = viewModel
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(state.posted) { if (state.posted) onPosted() }

    fun locate() {
        vm.onLocating()
        scope.launch {
            val loc = getCurrentLocation(context)
            vm.onLocation(loc?.latitude, loc?.longitude)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> if (granted.values.any { it }) locate() else vm.onLocationDenied() }

    Column(Modifier.fillMaxSize()) {
        FormTopBar("Pasang tugas", onClose)

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            state.serviceTitle?.let { t ->
                TipCard(
                    Icons.Outlined.Storefront,
                    "Memesan jasa dari ${state.serviceOwnerName.orEmpty()}",
                    "Formulir sudah terisi dari jasa \"$t\"" + (state.packageName?.let { " paket $it" } ?: "") +
                        ". Setelah terbit, penyedia jasa diberi tahu untuk melamar.",
                    modifier = Modifier.padding(top = 8.dp),
                )
            } ?: TipCard(
                Icons.AutoMirrored.Outlined.Assignment,
                "Bikin tugas yang mudah diambil",
                "Sebutkan hasil akhir, waktu, dan bukti yang kamu butuhkan. Tugas yang jelas lebih cepat dapat penggarap.",
                modifier = Modifier.padding(top = 8.dp),
                linkText = "Punya keahlian? Tawarkan jasa",
                onLink = onOfferService,
            )

            // ---------- tugasmu ----------
            FormSection("Tugasmu", "Judul dan deskripsi yang jelas bikin penggarap cepat paham.")
            FieldLabel("Judul tugas")
            FormTextField(state.title, vm::onTitle, "Contoh: Desain poster lomba 17-an", maxLength = 80)
            FieldLabel("Deskripsi")
            FormTextField(
                state.description, vm::onDescription,
                "Jelaskan yang harus dikerjakan, kapan, hasil akhirnya, dan bukti yang kamu butuhkan.",
                singleLine = false, minLines = 5, maxLength = 1000,
            )
            Spacer(Modifier.height(16.dp))
            TipCard(
                Icons.Outlined.Shield,
                "Jaga transaksi tetap aman",
                "Jangan cantumkan nomor WhatsApp, telepon, atau kontak pribadi. Bayar dan konfirmasi lewat Serabut.in " +
                    "supaya dana tetap ditahan aman dan admin bisa membantu kalau ada masalah.",
            )

            // ---------- form brief dari penyedia jasa ----------
            if (state.briefQuestions.isNotEmpty()) {
                FormSection("Brief dari penyedia jasa", "Wajib dijawab supaya penyedia jasa langsung paham kebutuhanmu.")
                state.briefQuestions.forEachIndexed { i, q ->
                    FieldLabel("${i + 1}. $q")
                    FormTextField(
                        state.briefAnswers.getOrElse(i) { "" }, { vm.onBriefAnswer(i, it) }, "Tulis jawabanmu",
                        singleLine = false, minLines = 2, maxLength = 300,
                    )
                }
            }

            // ---------- kategori ----------
            FormSection("Kategori", "Pilih yang paling dekat supaya tugasmu ketemu orang yang tepat.")
            Spacer(Modifier.height(12.dp))
            IconChipGroup {
                vm.config.categories.forEach { c ->
                    IconChip(c, categoryStyle(c).icon, state.category == c) { vm.onCategory(c) }
                }
            }

            // ---------- di mana dan kapan ----------
            FormSection("Di mana dan kapan", "Tentukan lokasi dan waktu supaya penggarap bisa menilai.")
            FieldLabel("Jenis tugas")
            OptionCards {
                OptionCard("Tatap muka", Icons.Outlined.LocationOn, state.type == TaskType.ONSITE) { vm.onType(TaskType.ONSITE) }
                OptionCard("Online", Icons.Outlined.Wifi, state.type == TaskType.ONLINE) { vm.onType(TaskType.ONLINE) }
            }
            if (state.type == TaskType.ONSITE) {
                if (state.myLevel < vm.config.faceToFaceMinLevel) {
                    Hint(
                        "Akunmu masih Level ${state.myLevel}. Tugas tatap muka butuh Level ${vm.config.faceToFaceMinLevel} (verifikasi KTP).",
                        error = true,
                    )
                }
                FieldLabel("Alamat / patokan")
                FormTextField(state.address, vm::onAddress, "Contoh: Balai RW 05, Jl. Kaliurang km 5", singleLine = false, minLines = 2)
                FieldLabel("Titik lokasi")
                PickerField(
                    Icons.Outlined.MyLocation,
                    when {
                        state.isLocating -> "Mencari lokasi..."
                        state.location != null -> "%.5f, %.5f".format(state.location!!.lat, state.location!!.lng)
                        else -> "Pakai lokasi saya sekarang"
                    },
                    placeholder = state.location == null,
                    enabled = !state.isLocating,
                    onClick = {
                        if (hasLocationPermission(context)) locate()
                        else permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    },
                )
                Hint("Penggarap check-in dalam radius ${vm.config.checkInRadiusM} m dari titik ini. Ambil titik saat kamu berada di lokasi tugas.")
            } else {
                Hint("Tugas online dikerjakan dari jarak jauh, hasilnya dikirim lewat aplikasi (misalnya desain, ketik, edit video).")
            }

            FieldLabel("Tanggal mulai")
            PickerField(
                Icons.Outlined.CalendarToday,
                state.startAt?.let { DATE_FORMAT.format(Date(it)) } ?: "Pilih tanggal",
                placeholder = state.startAt == null,
                onClick = {
                    val cal = Calendar.getInstance().apply { state.startAt?.let { timeInMillis = it } }
                    DatePickerDialog(context, { _, y, m, d ->
                        val base = Calendar.getInstance().apply {
                            state.startAt?.let { timeInMillis = it } ?: run { add(Calendar.HOUR_OF_DAY, 1); set(Calendar.MINUTE, 0) }
                            set(y, m, d); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        }
                        vm.onStartAt(base.timeInMillis)
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                        datePicker.minDate = System.currentTimeMillis() - 1000
                    }.show()
                },
            )
            FieldLabel("Jam mulai")
            PickerField(
                Icons.Outlined.Schedule,
                state.startAt?.let { TIME_FORMAT.format(Date(it)) } ?: "Pilih jam",
                placeholder = state.startAt == null,
                onClick = {
                    val cal = Calendar.getInstance().apply { state.startAt?.let { timeInMillis = it } }
                    TimePickerDialog(context, { _, h, min ->
                        val base = Calendar.getInstance().apply {
                            state.startAt?.let { timeInMillis = it }
                            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, min); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        }
                        vm.onStartAt(base.timeInMillis)
                    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
                },
            )
            FieldLabel("Perkiraan durasi")
            IconChipGroup {
                PostTaskViewModel.DURATIONS.forEach { d ->
                    IconChip(durationLabel(d), null, state.durationMin == d) { vm.onDuration(d) }
                }
            }

            // ---------- foto ----------
            FormSection("Foto lampiran", "Opsional. Foto membantu penggarap memahami kondisi nyata.")
            Spacer(Modifier.height(12.dp))
            PhotoPicker(state.photos, enabled = !state.isSubmitting, onAdd = vm::addPhotos, onRemove = vm::removePhoto)

            // ---------- bayaran ----------
            FormSection("Bayaran", "Dana ditahan dari saldomu dan baru diteruskan setelah kamu menyetujui hasilnya.")
            InfoPill("Minimal ${formatRupiah(PostTaskViewModel.MIN_PAY)} · biaya layanan ${state.feePercent}% dipotong dari bayaran")
            FieldLabel("Bayaran (Rp)")
            FormTextField(
                state.payInput, vm::onPay, "50000",
                number = true, prefix = "Rp",
                helper = when {
                    state.payLocked -> "Harga final dari penawaran yang kamu setujui, tidak bisa diubah."
                    state.pay > 0 -> "Penggarap menerima ${formatRupiah(FeeCalculator.netForWorker(state.pay, state.feePercent))}"
                    else -> null
                },
            )
            Hint(
                "Saldo tersedia ${state.available?.let(::formatRupiah) ?: "..."}" +
                    if (state.pay > 0) " · sisa setelah terbit ${formatRupiah((state.available ?: 0L) - state.pay)}" else "",
            )

            AgreementBox(
                state.agreed, vm::onAgree,
                "Saya setuju memakai Serabut.in hanya untuk kegiatan yang legal dan tidak melanggar aturan " +
                    "(bukan penipuan, perjudian, narkoba, SARA, pornografi, atau konten terlarang lainnya).",
            )

            state.progress?.let { Hint(it) }
            state.error?.let { Hint(it, error = true) }
            if (state.savedAsDraft) {
                Hint("Tugas tersimpan sebagai Draf. Kamu bisa menerbitkannya nanti dari Aktivitas > Tugas saya.")
            }
        }

        val short = state.available != null && state.available!! < state.pay
        val missing = vm.missing(state)
        BottomActionBar(
            note = when {
                missing != null && !short -> "Lengkapi dulu: ${missing.replaceFirstChar { it.lowercase() }}"
                else -> "Dana ditahan aman sampai kamu menyetujui hasil kerja."
            },
            label = when {
                state.isSubmitting -> "Memproses..."
                short -> "Top-up di Dompet"
                else -> "Danai dan terbitkan"
            },
            onClick = if (short) onGoToWallet else vm::submit,
            // Aktif hanya kalau semua isian lengkap dan persetujuan dicentang (atau saldo kurang -> ke Dompet)
            enabled = !state.isSubmitting && !state.savedAsDraft && (short || missing == null),
        )
    }
}

/** Deretan foto terpilih + kotak "Tambah foto" (maks. 5). */
@Composable
private fun PhotoPicker(photos: List<Uri>, enabled: Boolean, onAdd: (List<Uri>) -> Unit, onRemove: (Uri) -> Unit) {
    val left = PostTaskViewModel.MAX_PHOTOS - photos.size
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PostTaskViewModel.MAX_PHOTOS)
    ) { uris -> onAdd(uris) }
    LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(photos) { uri ->
            Box(Modifier.size(96.dp)) {
                UriImage(uri, Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)))
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .clickable(enabled = enabled) { onRemove(uri) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Close, contentDescription = "Hapus foto", tint = Color.White, modifier = Modifier.size(16.dp)) }
            }
        }
        if (left > 0) {
            item {
                Column(
                    Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(enabled = enabled) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("Tambah", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${photos.size}/${PostTaskViewModel.MAX_PHOTOS}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String, error: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 8.dp),
    )
}

private fun durationLabel(min: Int): String = if (min < 60) "$min menit" else "${min / 60} jam"

private val DATE_FORMAT = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
private val TIME_FORMAT = SimpleDateFormat("HH.mm", Locale.forLanguageTag("id-ID"))
