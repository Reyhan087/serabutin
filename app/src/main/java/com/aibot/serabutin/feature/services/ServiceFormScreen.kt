package com.aibot.serabutin.feature.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType

/** Tawarkan jasa (baru) atau ubah jasa milik sendiri. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceFormScreen(onBack: () -> Unit, onSaved: () -> Unit, vm: ServiceFormViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp)) { BackButton(onClick = onBack) }
        PageHeader(if (s.isEdit) "Ubah jasa" else "Tawarkan jasa")
        Text(
            "Tulis keahlian yang kamu tawarkan. Orang yang tertarik bisa memesannya langsung.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )
        if (s.isLoading) {
            Box(Modifier.fillMaxWidth().padding(32.dp)) { CircularProgressIndicator() }
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = s.title, onValueChange = vm::onTitle,
                label = { Text("Judul jasa") }, placeholder = { Text("Contoh: Les matematika SD-SMP") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Text("Kategori", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.config.categories.forEach { c ->
                    FilterChip(selected = s.category == c, onClick = { vm.onCategory(c) }, label = { Text(c) })
                }
            }
            Text("Cara kerja", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = s.type == TaskType.ONLINE, onClick = { vm.onType(TaskType.ONLINE) }, label = { Text("Online") })
                FilterChip(selected = s.type == TaskType.ONSITE, onClick = { vm.onType(TaskType.ONSITE) }, label = { Text("Tatap muka") })
            }
            OutlinedTextField(
                value = s.area, onValueChange = vm::onArea,
                label = { Text(if (s.type == TaskType.ONSITE) "Area layanan" else "Area layanan (opsional)") },
                placeholder = { Text("Contoh: Bandung, Coblong") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = s.priceInput, onValueChange = vm::onPrice,
                label = { Text("Harga mulai dari (Rp)") },
                supportingText = { if (s.price > 0) Text(formatRupiah(s.price)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = s.description, onValueChange = vm::onDescription,
                label = { Text("Deskripsi") },
                placeholder = { Text("Apa yang kamu kerjakan, pengalamanmu, dan yang perlu disiapkan pemesan") },
                minLines = 4, modifier = Modifier.fillMaxWidth(),
            )
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(
            onClick = vm::save,
            enabled = !s.isSaving,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp).height(52.dp),
        ) { Text(if (s.isSaving) "Menyimpan..." else if (s.isEdit) "Simpan perubahan" else "Tawarkan jasa") }
    }
}
