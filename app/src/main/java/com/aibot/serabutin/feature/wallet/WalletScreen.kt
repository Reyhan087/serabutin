package com.aibot.serabutin.feature.wallet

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

    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Dompet", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 24.dp)) }

        item {
            val w = state.wallet
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Saldo tersedia", style = MaterialTheme.typography.labelLarge)
                    if (w == null) CircularProgressIndicator()
                    else Text(formatRupiah(w.available), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Dana ditahan: ${formatRupiah(w?.held ?: 0)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Dana ditahan adalah bayaran tugas yang sudah kamu terbitkan dan belum selesai.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = viewModel::openTopUp, modifier = Modifier.weight(1f)) { Text("Top-up saldo") }
                OutlinedButton(onClick = viewModel::openWithdraw, modifier = Modifier.weight(1f)) { Text("Tarik saldo") }
            }
        }

        state.message?.let { msg ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(msg, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::dismissMessage) { Text("OK") }
                }
            }
        }
        if (state.withdrawals.isNotEmpty()) {
            item { Text("Pengajuan tarik saldo", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            items(state.withdrawals, key = { "wd-" + it.id }) { w ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${w.method} · ${w.accountNumber}", style = MaterialTheme.typography.bodyLarge)
                        Text("${w.status.label} · ${DATE_FORMAT.format(Date(w.createdAt))}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(formatRupiah(w.amount), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (!state.showTopUp && !state.showWithdraw) state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        item { Text("Riwayat transaksi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }

        if (state.transactions.isEmpty()) {
            item { Text("Belum ada transaksi.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(state.transactions, key = { it.id }) { tx ->
                TransactionRow(tx)
                HorizontalDivider()
            }
        }
    }

    if (state.showTopUp) TopUpDialog(state, viewModel)
    if (state.showWithdraw) WithdrawDialog(state, viewModel)
}

@Composable
private fun TransactionRow(tx: Transaction) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tx.type.label, style = MaterialTheme.typography.bodyLarge)
            Text(DATE_FORMAT.format(Date(tx.createdAt)), style = MaterialTheme.typography.bodySmall)
        }
        val positive = tx.type.sign > 0
        Text(
            (if (positive) "+" else "−") + formatRupiah(tx.amount),
            color = if (positive) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
        )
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
