package com.aibot.serabutin.feature.services

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.TipCard
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType

/** Tawarkan jasa (baru) atau ubah jasa milik sendiri. Tata letak sama dengan formulir Pasang tugas. */
@Composable
fun ServiceFormScreen(onBack: () -> Unit, onSaved: () -> Unit, vm: ServiceFormViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    Column(Modifier.fillMaxSize()) {
        FormTopBar(if (s.isEdit) "Ubah jasa" else "Tawarkan jasa", onBack)
        if (s.isLoading) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            TipCard(
                Icons.Outlined.Storefront,
                "Bikin jasa yang mudah dipesan",
                "Sebutkan apa yang kamu kerjakan, hasil yang didapat pemesan, dan pengalamanmu. Jasa yang jelas lebih cepat dipesan.",
                modifier = Modifier.padding(top = 8.dp),
            )

            FormSection("Jasamu", "Judul dan deskripsi yang jelas bikin pemesan cepat paham.")
            FieldLabel("Judul jasa")
            FormTextField(s.title, vm::onTitle, "Contoh: Les matematika SD-SMP", maxLength = 80)
            FieldLabel("Deskripsi")
            FormTextField(
                s.description, vm::onDescription,
                "Apa yang kamu kerjakan, pengalamanmu, dan yang perlu disiapkan pemesan.",
                singleLine = false, minLines = 5, maxLength = 1000,
            )
            Spacer(Modifier.height(16.dp))
            TipCard(
                Icons.Outlined.Shield,
                "Jaga transaksi tetap aman",
                "Jangan cantumkan nomor WhatsApp, telepon, atau kontak pribadi. Pesanan dan pembayaran lewat Serabut.in " +
                    "supaya dana tetap ditahan aman dan admin bisa membantu kalau ada masalah.",
            )

            FormSection("Kategori", "Pilih yang paling dekat supaya jasamu ketemu orang yang tepat.")
            Spacer(Modifier.height(12.dp))
            IconChipGroup {
                vm.config.categories.forEach { c ->
                    IconChip(c, categoryStyle(c).icon, s.category == c) { vm.onCategory(c) }
                }
            }

            FormSection("Cara kerja", "Kerjakan di lokasi pemesan atau dari jarak jauh.")
            FieldLabel("Jenis jasa")
            OptionCards {
                OptionCard("Tatap muka", Icons.Outlined.LocationOn, s.type == TaskType.ONSITE) { vm.onType(TaskType.ONSITE) }
                OptionCard("Online", Icons.Outlined.Wifi, s.type == TaskType.ONLINE) { vm.onType(TaskType.ONLINE) }
            }
            FieldLabel(if (s.type == TaskType.ONSITE) "Area layanan" else "Area layanan (opsional)")
            FormTextField(s.area, vm::onArea, "Contoh: Bandung, Coblong")

            FormSection("Harga", "Harga awal. Pemesan bisa menyesuaikan saat memesan.")
            InfoPill("Minimal Rp10.000 · biaya layanan dipotong saat dana cair")
            FieldLabel("Harga mulai dari (Rp)")
            FormTextField(
                s.priceInput, vm::onPrice, "50000",
                number = true, prefix = "Rp",
                helper = if (s.price > 0) formatRupiah(s.price) else null,
            )

            s.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 12.dp),
                )
            }
        }
        val missing = vm.missing(s)
        BottomActionBar(
            note = missing?.let { "Lengkapi dulu: ${it.replaceFirstChar { c -> c.lowercase() }}" }
                ?: "Jasa bisa kamu ubah atau nonaktifkan kapan saja.",
            label = if (s.isSaving) "Menyimpan..." else if (s.isEdit) "Simpan perubahan" else "Tawarkan jasa",
            onClick = vm::save,
            enabled = !s.isSaving && missing == null,
        )
    }
}
