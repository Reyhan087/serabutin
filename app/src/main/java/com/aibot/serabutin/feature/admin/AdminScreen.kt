package com.aibot.serabutin.feature.admin

import androidx.activity.compose.BackHandler
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Base64Image
import com.aibot.serabutin.core.util.formatDateTime
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aibot.serabutin.core.designsystem.BackdropStyle
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.ListRow
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.UseBackdrop
import com.aibot.serabutin.core.designsystem.pressClickable
import com.aibot.serabutin.core.util.formatRupiah

/** Menu bawah konsol admin. */
private enum class AdminTab(val label: String, val icon: ImageVector, val iconSelected: ImageVector) {
    SUMMARY("Ringkasan", Icons.Outlined.SpaceDashboard, Icons.Filled.SpaceDashboard),
    VERIFICATION("Verifikasi", Icons.Outlined.VerifiedUser, Icons.Filled.VerifiedUser),
    DISPUTES("Sengketa", Icons.Outlined.Gavel, Icons.Filled.Gavel),
    WITHDRAWALS("Penarikan", Icons.Outlined.Payments, Icons.Filled.Payments),
    ACCOUNT("Akun", Icons.Outlined.Person, Icons.Filled.Person),
}

/**
 * S-21 Konsol Admin. Akun admin langsung masuk ke sini setelah login dan tidak memakai app pengguna
 * (Beranda, Cari, Buat, Aktivitas, Dompet). Menu bawah sendiri: Ringkasan, tiga antrian, dan Akun.
 * ViewModel tiap antrian terikat ke layar ini, jadi Ringkasan dan tab antrian memakai data yang sama.
 */
@Composable
fun AdminScreen(onSignedOut: () -> Unit) {
    UseBackdrop(BackdropStyle.None)
    var tab by rememberSaveable { mutableStateOf(AdminTab.SUMMARY) }
    // Tombol kembali di tab lain kembali ke Ringkasan; di Ringkasan menutup aplikasi.
    BackHandler(enabled = tab != AdminTab.SUMMARY) { tab = AdminTab.SUMMARY }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = { AdminBottomBar(tab, onSelect = { tab = it }) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PageHeader(if (tab == AdminTab.SUMMARY) "Konsol Admin" else tab.label)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    AdminTab.SUMMARY -> SummarySection(onOpen = { tab = it })
                    AdminTab.VERIFICATION -> Padded { VerificationSection() }
                    AdminTab.DISPUTES -> Padded { DisputesSection() }
                    AdminTab.WITHDRAWALS -> Padded { WithdrawalsSection() }
                    AdminTab.ACCOUNT -> AccountSection(onSignedOut)
                }
            }
        }
    }
}

@Composable
private fun Padded(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = ScreenPadding)) { content() }
}

@Composable
private fun AdminBottomBar(current: AdminTab, onSelect: (AdminTab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            AdminTab.entries.forEach { t ->
                val selected = t == current
                val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 32.dp),
                            onClick = { onSelect(t) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(if (selected) t.iconSelected else t.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(t.label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                }
            }
        }
    }
}

/** Ringkasan: jumlah yang menunggu di tiap antrian; ketuk untuk membuka antriannya. */
@Composable
private fun SummarySection(
    onOpen: (AdminTab) -> Unit,
    verification: AdminViewModel = viewModel(),
    disputes: AdminDisputesViewModel = viewModel(),
    withdrawals: AdminWithdrawalsViewModel = viewModel(),
) {
    val v by verification.state.collectAsState()
    val d by disputes.state.collectAsState()
    val w by withdrawals.state.collectAsState()
    val pendingW = w.pending
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Yang perlu ditangani hari ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SummaryCard(AdminTab.VERIFICATION, v.pending?.size, "pengajuan verifikasi menunggu", onOpen)
        SummaryCard(AdminTab.DISPUTES, d.open?.size, "sengketa belum diputus", onOpen)
        SummaryCard(
            AdminTab.WITHDRAWALS, pendingW?.size,
            if (pendingW.isNullOrEmpty()) "penarikan menunggu"
            else "penarikan menunggu · total ${formatRupiah(pendingW.sumOf { it.amount })}",
            onOpen,
        )
    }
}

@Composable
private fun SummaryCard(tab: AdminTab, count: Int?, caption: String, onOpen: (AdminTab) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().pressClickable { onOpen(tab) },
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconWell(tab.icon, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(tab.label, style = MaterialTheme.typography.titleSmall)
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(count?.toString() ?: "…", style = MaterialTheme.typography.headlineMedium)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

/** Akun admin: nama, email, peran, dan tombol keluar. */
@Composable
private fun AccountSection(onSignedOut: () -> Unit, viewModel: AdminAccountViewModel = viewModel()) {
    val name by viewModel.name.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconWell(Icons.Outlined.AdminPanelSettings, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(name ?: "Admin", style = MaterialTheme.typography.titleMedium)
                Text(viewModel.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "Akun admin hanya untuk memeriksa verifikasi, memutus sengketa, dan memproses penarikan. " +
                "Untuk memakai aplikasi sebagai pengguna, masuk dengan akun biasa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        Hairline()
        ListRow(
            Icons.AutoMirrored.Outlined.Logout, "Keluar",
            onClick = { viewModel.signOut(); onSignedOut() },
            titleColor = MaterialTheme.colorScheme.error,
            iconTint = MaterialTheme.colorScheme.error,
            showChevron = false,
        )
        Hairline()
    }
}

@Composable
private fun VerificationSection(viewModel: AdminViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.selected != null) { viewModel.close() }

    if (state.selected == null) QueueList(state, viewModel) else ReviewDetail(state, viewModel)

    if (state.showReject) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) viewModel.cancelReject() },
            title = { Text("Tolak verifikasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.rejectReason, onValueChange = viewModel::onReason,
                        label = { Text("Alasan (dibaca pengguna)") },
                        placeholder = { Text("Contoh: Foto KTP buram, nama tidak terbaca") },
                        minLines = 2, modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { Button(onClick = viewModel::reject, enabled = !state.isSubmitting) { Text("Tolak") } },
            dismissButton = { TextButton(onClick = viewModel::cancelReject) { Text("Batal") } },
        )
    }
}

@Composable
private fun QueueList(state: AdminUiState, vm: AdminViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Antrian verifikasi", style = MaterialTheme.typography.labelLarge)
                    Text("${state.pending?.size ?: "…"}", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        val list = state.pending
        when {
            list == null -> item { CircularProgressIndicator() }
            list.isEmpty() -> item { Text("Tidak ada pengajuan yang menunggu.") }
            else -> items(list, key = { it.uid }) { v ->
                Card(onClick = { vm.open(v) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(v.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("${v.city} · diajukan ${formatDateTime(v.submittedAt)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewDetail(state: AdminUiState, vm: AdminViewModel) {
    val v = state.selected ?: return
    Column(Modifier.fillMaxSize().padding(vertical = 16.dp)) {
        BackButton(onClick = vm::close, label = "Antrian", enabled = !state.isSubmitting)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(v.displayName, style = MaterialTheme.typography.headlineSmall)
            Text("${v.city} · diajukan ${formatDateTime(v.submittedAt)}", style = MaterialTheme.typography.bodySmall)
            Text("Cek: nama di KTP sama dengan nama akun, dan wajah di selfie sama dengan foto KTP.", style = MaterialTheme.typography.bodySmall)
            if (state.loadingImages) CircularProgressIndicator()
            else {
                Text("KTP", style = MaterialTheme.typography.titleSmall)
                Base64Image(state.ktp, Modifier.fillMaxWidth().height(220.dp))
                Text("Selfie", style = MaterialTheme.typography.titleSmall)
                Base64Image(state.selfie, Modifier.fillMaxWidth().height(320.dp))
            }
            if (!state.showReject) state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::askReject, enabled = !state.isSubmitting, modifier = Modifier.weight(1f)) { Text("Tolak") }
            Button(onClick = vm::approve, enabled = !state.isSubmitting && !state.loadingImages, modifier = Modifier.weight(1f)) {
                Text(if (state.isSubmitting) "Memproses..." else "Setujui (L2)")
            }
        }
    }
}
