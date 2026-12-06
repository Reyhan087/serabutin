package com.aibot.serabutin.feature.wallet

import androidx.compose.foundation.layout.Box
import com.aibot.serabutin.ui.theme.StatusProblem
import androidx.compose.foundation.border
import com.aibot.serabutin.core.designsystem.BackdropStyle
import com.aibot.serabutin.core.designsystem.UseBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SectionHeader
import com.aibot.serabutin.ui.theme.StatusDone
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** S-14 Dompet: saldo tersedia, dana ditahan, riwayat transaksi, tombol Top-up (S-15). */
@Composable
fun WalletScreen(modifier: Modifier = Modifier, viewModel: WalletViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val side = Modifier.padding(horizontal = ScreenPadding)
    UseBackdrop(BackdropStyle.Subtle)

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { PageHeader("Dompet") }

        // ---------- saldo: angka besar, tanpa kartu ----------
        item {
            val w = state.wallet
            Column(side.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Saldo tersedia", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (w == null) CircularProgressIndicator(Modifier.padding(vertical = 8.dp))
                else Text(formatRupiah(w.available), style = MaterialTheme.typography.displaySmall)
            }
        }
        item {
            Row(
                side.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color.White).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Dana ditahan ${formatRupiah(state.wallet?.held ?: 0)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Bayaran tugas yang sudah kamu terbitkan dan belum selesai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Row(side.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = viewModel::openTopUp, modifier = Modifier.weight(1f).height(44.dp)) { IconLabel(Icons.Outlined.Add, "Isi saldo") }
                OutlinedButton(onClick = viewModel::openWithdraw, modifier = Modifier.weight(1f).height(44.dp)) { IconLabel(Icons.Outlined.ArrowUpward, "Tarik saldo") }
            }
        }

        state.message?.let { msg ->
            item {
                Row(
                    side.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::dismissMessage) { Text("OK") }
                }
            }
        }
        if (!state.showTopUp && !state.showWithdraw) state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side.padding(top = 12.dp)) } }

        if (state.withdrawals.isNotEmpty()) {
            item { SectionHeader("Pengajuan tarik saldo", side.padding(top = 28.dp)) }
            items(state.withdrawals, key = { "wd-" + it.id }) { w ->
                LedgerRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "${w.method} · ${w.accountNumber}",
                    subtitle = "${w.status.label} · ${DATE_FORMAT.format(Date(w.createdAt))}",
                    amount = formatRupiah(w.amount),
                    amountColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        item { SectionHeader("Riwayat transaksi", side.padding(top = 28.dp)) }
        if (state.transactions.isEmpty()) {
            item {
                Text(
                    "Belum ada transaksi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 4.dp),
                )
            }
        } else {
            items(state.transactions, key = { it.id }) { tx -> TransactionRow(tx) }
        }
    }

    if (state.showTopUp) TopUpDialog(state, viewModel)
    if (state.showWithdraw) WithdrawDialog(state, viewModel)
}

@Composable
private fun TransactionRow(tx: Transaction) {
    val positive = tx.type.sign > 0
    LedgerRow(
        icon = if (positive) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast,
        title = tx.type.label,
        subtitle = DATE_FORMAT.format(Date(tx.createdAt)),
        amount = (if (positive) "+" else "−") + formatRupiah(tx.amount),
        amountColor = if (positive) StatusDone else MaterialTheme.colorScheme.onSurface,
        // Panah masuk hijau, panah keluar merah (nominal keluar tetap gelap supaya tidak terlalu mencolok).
        accent = if (positive) StatusDone else StatusProblem,
    )
}

/** Baris riwayat: ikon arah dana, judul, tanggal, nominal rata kanan; pemisah garis tipis. */
@Composable
private fun LedgerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    amount: String,
    amountColor: Color,
    accent: Color? = null,   // diisi = ikon berwarna di wadah berwarna lembut
) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (accent != null) {
                Box(Modifier.size(36.dp).background(accent.copy(alpha = 0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            } else {
                IconWell(icon, size = 36.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(amount, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = amountColor)
        }
        Hairline(Modifier.padding(end = ScreenPadding), inset = ScreenPadding + 50.dp)
    }
}

/** S-15 Top-up simulasi: tidak ada uang sungguhan, saldo langsung bertambah. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopUpDialog(state: WalletUiState, viewModel: WalletViewModel) {
    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) viewModel.closeTopUp() },
        title = { Text("Top-up saldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Ini top-up simulasi untuk demo, tidak ada uang sungguhan. Maksimal Rp1.000.000 sekali top-up.",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WalletViewModel.PRESETS.forEach { amount ->
                        FilterChip(
                            selected = state.topUpInput == amount.toString(),
                            onClick = { viewModel.pickPreset(amount) },
                            label = { Text(formatRupiah(amount)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = state.topUpInput,
                    onValueChange = viewModel::onTopUpInput,
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        state.topUpInput.toLongOrNull()?.let { Text(formatRupiah(it)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = viewModel::submitTopUp, enabled = !state.isSubmitting) {
                Text(if (state.isSubmitting) "Memproses..." else "Top-up")
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::closeTopUp, enabled = !state.isSubmitting) { Text("Batal") }
        },
    )
}

/** S-15 Tarik Saldo: diproses manual oleh Admin (simulasi, tidak ada transfer sungguhan). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WithdrawDialog(state: WalletUiState, viewModel: WalletViewModel) {
    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) viewModel.closeWithdraw() },
        title = { Text("Tarik saldo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo tersedia ${formatRupiah(state.wallet?.available ?: 0)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = state.wdAmount, onValueChange = viewModel::onWdAmount,
                    label = { Text("Nominal (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { state.wdAmount.toLongOrNull()?.let { Text(formatRupiah(it)) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Tujuan", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WalletViewModel.WITHDRAW_METHODS.forEach { m ->
                        FilterChip(selected = state.wdMethod == m, onClick = { viewModel.onWdMethod(m) }, label = { Text(m) })
                    }
                }
                OutlinedTextField(
                    value = state.wdAccountNumber, onValueChange = viewModel::onWdAccountNumber,
                    label = { Text("No. rekening / no. HP e-wallet") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.wdAccountName, onValueChange = viewModel::onWdAccountName,
                    label = { Text("Nama pemilik") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Saldo langsung dipotong dan diproses Admin. Kalau ditolak, saldo kembali utuh.", style = MaterialTheme.typography.bodySmall)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = viewModel::submitWithdraw, enabled = !state.isSubmitting) {
                Text(if (state.isSubmitting) "Memproses..." else "Ajukan")
            }
        },
        dismissButton = { TextButton(onClick = viewModel::closeWithdraw, enabled = !state.isSubmitting) { Text("Batal") } },
    )
}

private val DATE_FORMAT = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
