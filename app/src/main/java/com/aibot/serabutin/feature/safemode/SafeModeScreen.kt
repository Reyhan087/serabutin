package com.aibot.serabutin.feature.safemode

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.StatusDone
import com.aibot.serabutin.ui.theme.StatusProblem
import android.Manifest
import com.aibot.serabutin.core.designsystem.BackButton
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.location.getCurrentLocation
import com.aibot.serabutin.core.location.hasLocationPermission
import com.aibot.serabutin.core.util.formatDateTime
import com.aibot.serabutin.domain.model.TaskStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val CHECKLIST = listOf(
    "Keluarga/teman sudah tahu alamat dan jam tugas ini",
    "Baterai HP lebih dari 30% dan data seluler aktif",
    "Bertemu di area yang ramai atau terbuka bila memungkinkan",
    "Tidak menyerahkan barang berharga atau data pribadi di luar aplikasi",
)

@Composable
fun SafeModeScreen(onBack: () -> Unit, onSubmitProof: (String) -> Unit, viewModel: SafeModeViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checked = remember { mutableStateListOf<Int>() }

    fun doCheckIn() {
        viewModel.onCheckingStarted()
        scope.launch { viewModel.onLocation(getCurrentLocation(context)) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) doCheckIn() else viewModel.onPermissionDenied()
    }

    fun emergency(sms: Boolean) {
        val contact = state.contact ?: return
        scope.launch {
            val loc = if (hasLocationPermission(context)) getCurrentLocation(context) else null
            viewModel.logEmergency(loc)
            val task = state.task
            val intent = if (sms) {
                val maps = loc?.let { "https://maps.google.com/?q=${it.latitude},${it.longitude}" } ?: "(lokasi tidak tersedia)"
                val body = "DARURAT dari Serabut.in. Saya sedang mengerjakan \"${task?.title}\" di ${task?.address}. Lokasi saya: $maps"
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.phone}")).putExtra("sms_body", body)
            } else {
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
            }
            runCatching { context.startActivity(intent) }
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        BackButton(onClick = onBack)
        val task = state.task
        if (task == null) {
            CircularProgressIndicator()
        } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconText(Icons.Outlined.Shield, "Mode Aman", style = MaterialTheme.typography.headlineSmall, iconSize = 26)
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            IconText(Icons.Outlined.Place, task.address.orEmpty(), style = MaterialTheme.typography.bodyMedium, iconTint = StatusProblem, maxLines = 2)

            // ---------- check-in ----------
            val checkIn = state.session?.checkIn
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (checkIn != null) {
                        IconText(Icons.Outlined.CheckCircle, "Sudah check-in ${formatDateTime(checkIn.at)}", style = MaterialTheme.typography.titleSmall, iconTint = StatusDone)
                        Text("Jarak dari titik tugas ± ${checkIn.distanceM.toInt()} m", style = MaterialTheme.typography.bodySmall)
                        Timer(startAt = checkIn.at, durationMin = task.durationMin)
                    } else {
                        Text("Check-in di lokasi tugas", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Kamu harus berada dalam radius ${viewModel.config.checkInRadiusM} m dari titik lokasi tugas.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        state.lastDistanceM?.let {
                            Text(
                                "Kamu berjarak $it m dari lokasi. Dekati lokasi tugas lalu coba lagi.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = {
                                if (hasLocationPermission(context)) doCheckIn()
                                else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            enabled = !state.isChecking && state.session != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) { IconLabel(Icons.Outlined.MyLocation, if (state.isChecking) "Mencari lokasi..." else "Check-in sekarang") }
                    }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            // ---------- checklist ----------
            Text("Checklist keamanan", style = MaterialTheme.typography.titleSmall)
            CHECKLIST.forEachIndexed { i, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = i in checked, onCheckedChange = { if (it) checked.add(i) else checked.remove(i) })
                    Text(item, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // ---------- darurat ----------
            Text("Kontak darurat", style = MaterialTheme.typography.titleSmall)
            val contact = state.contact
            if (contact == null) {
                Text("Kontak darurat belum diisi di profil.", style = MaterialTheme.typography.bodySmall)
            } else {
                Text("${contact.name} · ${contact.phone}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { emergency(sms = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                    ) { IconLabel(Icons.Outlined.Call, "Telepon") }
                    OutlinedButton(onClick = { emergency(sms = true) }, modifier = Modifier.weight(1f)) { IconLabel(Icons.Outlined.Sms, "SMS lokasi") }
                }
                Text(
                    "Menekan tombol ini mencatat waktu kejadian untuk Admin, lalu membuka aplikasi telepon/SMS.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (task != null && task.status in setOf(TaskStatus.IN_PROGRESS, TaskStatus.REVISION)) {
            Button(
                onClick = { onSubmitProof(task.id) },
                enabled = state.session?.checkIn != null,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) { Text(if (state.session?.checkIn != null) "Kirim hasil kerja" else "Check-in dulu sebelum kirim hasil") }
        }
    }
}

/** Sisa waktu dari check-in + durasi; tetap benar walau aplikasi sempat ditutup. */
@Composable
private fun Timer(startAt: Long, durationMin: Int) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(1_000); now = System.currentTimeMillis() }
    }
    val end = startAt + durationMin * 60_000L
    val left = end - now
    val mins = abs(left) / 60_000
    val secs = (abs(left) / 1_000) % 60
    val text = "%02d:%02d:%02d".format(mins / 60, mins % 60, secs)
    if (left >= 0) {
        IconText(Icons.Outlined.Timer, "Sisa waktu $text", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, iconSize = 24)
    } else {
        IconText(Icons.Outlined.Timer, "Lewat $text dari perkiraan", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error, iconTint = MaterialTheme.colorScheme.error, iconSize = 24)
    }
}
