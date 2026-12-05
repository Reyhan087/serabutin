package com.aibot.serabutin.feature.posttask

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import com.aibot.serabutin.core.designsystem.IconLabel
import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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

private val STEP_TITLES = listOf("Info dasar", "Jenis & lokasi", "Bayaran & waktu", "Ringkasan")

/** S-16 Pasang Tugas: formulir 4 langkah, diakhiri "Danai dan Terbitkan". */
@Composable
fun PostTaskScreen(
    onClose: () -> Unit,
    onPosted: () -> Unit,
    onGoToWallet: () -> Unit,
    viewModel: PostTaskViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.posted) { if (state.posted) onPosted() }
    BackHandler { if (!viewModel.back()) onClose() }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pasang Tugas", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Tutup") }
        }
        Text(
            "Langkah ${state.step + 1} dari 4: ${STEP_TITLES[state.step]}",
            style = MaterialTheme.typography.labelLarge,
        )
        LinearProgressIndicator(
            progress = { (state.step + 1) / 4f },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        state.serviceTitle?.let { t ->
            Text(
                "Memesan jasa \"$t\" dari ${state.serviceOwnerName.orEmpty()}. Setelah terbit, penyedia jasa diberi tahu untuk melamar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.step) {
                0 -> StepBasics(state, viewModel)
                1 -> StepTypeLocation(state, viewModel)
                2 -> StepPayTime(state, viewModel)
                else -> StepSummary(state, viewModel)
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.savedAsDraft) {
                Text(
                    "Tugas tersimpan sebagai Draf. Kamu bisa menerbitkannya nanti dari tab Aktivitas.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.step > 0) {
                OutlinedButton(onClick = { viewModel.back() }, modifier = Modifier.weight(1f), enabled = !state.isSubmitting) {
                    Text("Kembali")
                }
            }
            if (state.step < PostTaskViewModel.LAST_STEP) {
                Button(onClick = viewModel::next, modifier = Modifier.weight(1f)) { Text("Lanjut") }
            } else {
                val short = (state.available ?: 0L) < state.pay
                if (short) {
                    Button(onClick = onGoToWallet, modifier = Modifier.weight(1f)) { Text("Top-up di Dompet") }
                } else {
                    Button(
                        onClick = viewModel::publish,
                        modifier = Modifier.weight(1f),
                        enabled = !state.isSubmitting && !state.savedAsDraft,
                    ) { Text(if (state.isSubmitting) "Memproses..." else "Danai dan Terbitkan") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepBasics(state: PostTaskUiState, vm: PostTaskViewModel) {
    OutlinedTextField(
        value = state.title, onValueChange = vm::onTitle,
        label = { Text("Judul tugas") }, placeholder = { Text("Contoh: Desain poster lomba 17-an") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.description, onValueChange = vm::onDescription,
        label = { Text("Deskripsi") },
        placeholder = { Text("Apa yang harus dikerjakan, hasil yang diharapkan, alat yang perlu dibawa") },
        minLines = 4, modifier = Modifier.fillMaxWidth(),
    )
    Text("Kategori", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        vm.config.categories.forEach { c ->
            FilterChip(selected = state.category == c, onClick = { vm.onCategory(c) }, label = { Text(c) })
        }
    }
}

@Composable
private fun StepTypeLocation(state: PostTaskUiState, vm: PostTaskViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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

    Text("Jenis tugas", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.type == TaskType.ONLINE, onClick = { vm.onType(TaskType.ONLINE) },
            label = { Text("Online (dari mana saja)") },
        )
        FilterChip(
            selected = state.type == TaskType.ONSITE, onClick = { vm.onType(TaskType.ONSITE) },
            label = { Text("Tatap muka") },
        )
    }

    if (state.type == TaskType.ONSITE) {
        if (state.myLevel < vm.config.faceToFaceMinLevel) {
            Text(
                "Akunmu masih Level ${state.myLevel}. Tugas tatap muka butuh Level ${vm.config.faceToFaceMinLevel} (verifikasi KTP).",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        OutlinedTextField(
            value = state.address, onValueChange = vm::onAddress,
            label = { Text("Alamat / patokan") },
            placeholder = { Text("Contoh: Balai RW 05, Jl. Kaliurang km 5") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = {
                if (hasLocationPermission(context)) locate()
                else permissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            },
            enabled = !state.isLocating,
            modifier = Modifier.fillMaxWidth(),
        ) { IconLabel(Icons.Outlined.MyLocation, if (state.isLocating) "Mencari lokasi..." else "Pakai lokasi saya sekarang") }
        state.location?.let {
            Text(
                "Titik lokasi: %.5f, %.5f".format(it.lat, it.lng),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Penggarap harus check-in dalam radius ${vm.config.checkInRadiusM} m dari titik ini. " +
                    "Ambil titik saat kamu berada di lokasi tugas.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    } else {
        Text(
            "Tugas online dikerjakan dari jarak jauh, hasilnya dikirim lewat aplikasi (misalnya desain, ketik, edit video).",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPayTime(state: PostTaskUiState, vm: PostTaskViewModel) {
    val context = LocalContext.current

    OutlinedTextField(
        value = state.payInput, onValueChange = vm::onPay,
        label = { Text("Bayaran (Rp)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
            if (state.pay > 0) Text(
                "${formatRupiah(state.pay)} · penggarap menerima " +
                    formatRupiah(FeeCalculator.netForWorker(state.pay, state.feePercent)) +
                    " setelah biaya layanan ${state.feePercent}%"
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )

    Text("Waktu mulai", style = MaterialTheme.typography.titleSmall)
    OutlinedButton(
        onClick = {
            val cal = Calendar.getInstance().apply { state.startAt?.let { timeInMillis = it } }
            DatePickerDialog(context, { _, y, m, d ->
                TimePickerDialog(context, { _, h, min ->
                    val picked = Calendar.getInstance().apply { set(y, m, d, h, min, 0); set(Calendar.MILLISECOND, 0) }
                    vm.onStartAt(picked.timeInMillis)
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                datePicker.minDate = System.currentTimeMillis() - 1000
            }.show()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(state.startAt?.let { DATE_FORMAT.format(Date(it)) } ?: "Pilih tanggal & jam") }

    Text("Perkiraan durasi", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PostTaskViewModel.DURATIONS.forEach { d ->
            FilterChip(selected = state.durationMin == d, onClick = { vm.onDuration(d) }, label = { Text(durationLabel(d)) })
        }
    }
}

@Composable
private fun StepSummary(state: PostTaskUiState, vm: PostTaskViewModel) {
    val fee = FeeCalculator.fee(state.pay, state.feePercent)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(state.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(state.category, style = MaterialTheme.typography.labelLarge)
            Text(state.description, style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            SummaryRow("Jenis", if (state.type == TaskType.ONLINE) "Online" else "Tatap muka")
            if (state.type == TaskType.ONSITE) SummaryRow("Lokasi", state.address)
            SummaryRow("Mulai", state.startAt?.let { DATE_FORMAT.format(Date(it)) } ?: "-")
            SummaryRow("Durasi", durationLabel(state.durationMin))
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SummaryRow("Bayaran (ditahan dari saldomu)", formatRupiah(state.pay), bold = true)
            SummaryRow("Biaya layanan ${state.feePercent}% (dipotong dari bayaran)", formatRupiah(fee))
            SummaryRow("Diterima penggarap", formatRupiah(state.pay - fee))
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            SummaryRow("Saldo tersedia", state.available?.let(::formatRupiah) ?: "...")
            SummaryRow("Sisa saldo setelah terbit", formatRupiah((state.available ?: 0L) - state.pay))
        }
    }
    Text(
        "Bayaran ditahan dulu (escrow) dan baru diteruskan ke penggarap setelah kamu menyetujui hasilnya. " +
            "Selama belum ada penggarap, tugas bisa dibatalkan dan dana kembali utuh.",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.SemiBold else null)
    }
}

private fun durationLabel(min: Int): String = if (min < 60) "$min menit" else "${min / 60} jam"

private val DATE_FORMAT = SimpleDateFormat("EEEE, d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
