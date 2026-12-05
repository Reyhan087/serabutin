package com.aibot.serabutin.feature.services

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.AgreementBox
import com.aibot.serabutin.core.designsystem.BottomActionBar
import com.aibot.serabutin.core.designsystem.DashedButton
import com.aibot.serabutin.core.designsystem.FieldLabel
import com.aibot.serabutin.core.designsystem.FormSection
import com.aibot.serabutin.core.designsystem.FormTextField
import com.aibot.serabutin.core.designsystem.FormTopBar
import com.aibot.serabutin.core.designsystem.IconChip
import com.aibot.serabutin.core.designsystem.IconChipGroup
import com.aibot.serabutin.core.designsystem.OptionCard
import com.aibot.serabutin.core.designsystem.OptionCards
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.TipCard
import com.aibot.serabutin.core.designsystem.UriImage
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.ui.theme.Sky50
import com.aibot.serabutin.ui.theme.SurfaceMuted

/** Tawarkan jasa (baru) atau ubah jasa milik sendiri: satu halaman, paket harga, form brief, portofolio. */
@Composable
fun ServiceFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onPostTask: () -> Unit = {},
    vm: ServiceFormViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }
    val busy = s.isSaving

    Column(Modifier.fillMaxSize()) {
        FormTopBar(if (s.isEdit) "Ubah jasa" else "Tawarkan jasa", onBack)
        if (s.isLoading) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            if (!s.isEdit) {
                TipCard(
                    Icons.Outlined.Storefront,
                    "Ini untuk menawarkan keahlianmu",
                    "Orang lain memesan jasamu, lalu kamu yang mengerjakan. Kalau kamu butuh orang lain mengerjakan sesuatu, pakai Pasang tugas.",
                    modifier = Modifier.padding(top = 8.dp),
                    linkText = "Pindah ke Pasang tugas",
                    onLink = onPostTask,
                )
            }

            // ---------- jasamu ----------
            FormSection("Jasamu", "Nama dan deskripsi yang jelas bikin pemesan cepat paham.")
            FieldLabel("Nama jasa")
            FormTextField(s.title, vm::onTitle, "Contoh: Les matematika SD-SMP", maxLength = 80)
            FieldLabel("Deskripsi")
            FormTextField(
                s.description, vm::onDescription,
                "Apa yang kamu kerjakan, hasil yang didapat pemesan, dan pengalamanmu.",
                singleLine = false, minLines = 5, maxLength = 1000,
            )
            Spacer(Modifier.height(16.dp))
            TipCard(
                Icons.Outlined.Shield,
                "Jaga transaksi tetap aman",
                "Jangan cantumkan nomor WhatsApp, telepon, atau kontak pribadi. Pesanan dan pembayaran lewat Serabut.in " +
                    "supaya dana tetap ditahan aman dan admin bisa membantu kalau ada masalah.",
            )

            // ---------- kategori ----------
            FormSection("Kategori", "Pilih yang paling dekat supaya jasamu ketemu orang yang tepat.")
            Spacer(Modifier.height(12.dp))
            IconChipGroup {
                vm.config.categories.forEach { c ->
                    IconChip(c, categoryStyle(c).icon, s.category == c) { vm.onCategory(c) }
                }
            }

            // ---------- paket harga ----------
            FormSection("Paket harga", "Buat 1 sampai ${ServiceFormViewModel.MAX_PACKAGES} paket, misalnya Dasar, Standar, Lengkap.")
            Spacer(Modifier.height(12.dp))
            PackageSummary(s)
            s.packages.forEachIndexed { i, p ->
                PackageCard(
                    index = i,
                    count = s.packages.size,
                    p = p,
                    enabled = !busy,
                    vm = vm,
                )
            }
            DashedButton(
                if (s.packages.size >= ServiceFormViewModel.MAX_PACKAGES) "Maksimal ${ServiceFormViewModel.MAX_PACKAGES} paket" else "Tambah paket",
                onClick = vm::addPackage,
                enabled = !busy && s.packages.size < ServiceFormViewModel.MAX_PACKAGES,
                modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 12.dp),
            )
            NoteBox("Pemesan memilih salah satu paket yang ditampilkan. Paket yang tidak dicentang \"Tampilkan\" disimpan sebagai cadangan.")

            FieldLabel("Harga mulai dari")
            ReadOnlyField(
                if (s.priceFrom > 0) formatRupiah(s.priceFrom) else "Isi harga paket dulu",
                placeholder = s.priceFrom <= 0,
                helper = "Otomatis dari paket aktif termurah.",
            )

            // ---------- form brief ----------
            FormSection(
                "Form brief (opsional)",
                "Pertanyaan yang wajib dijawab pemesan sebelum memesan, supaya kamu langsung paham kebutuhannya.",
            )
            s.briefQuestions.forEachIndexed { i, q ->
                FieldLabel("Pertanyaan ${i + 1}")
                FormTextField(
                    q, { vm.onQuestion(i, it) }, "Contoh: Kelas berapa dan materi apa yang mau dipelajari?",
                    maxLength = 150, singleLine = false,
                    trailing = {
                        IconButton(onClick = { vm.removeQuestion(i) }, enabled = !busy) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus pertanyaan")
                        }
                    },
                )
            }
            if (s.briefQuestions.size < ServiceFormViewModel.MAX_QUESTIONS) {
                DashedButton(
                    if (s.briefQuestions.isEmpty()) "Buat form brief" else "Tambah pertanyaan",
                    onClick = vm::addQuestion,
                    enabled = !busy,
                    modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 12.dp),
                )
            }

            // ---------- jenis jasa ----------
            FormSection("Jenis jasa", "Kerjakan dari jarak jauh atau datang ke lokasi pemesan.")
            Spacer(Modifier.height(12.dp))
            OptionCards {
                OptionCard("Online", Icons.Outlined.Wifi, s.type == TaskType.ONLINE) { vm.onType(TaskType.ONLINE) }
                OptionCard("Tatap muka", Icons.Outlined.LocationOn, s.type == TaskType.ONSITE) { vm.onType(TaskType.ONSITE) }
            }
            FieldLabel(if (s.type == TaskType.ONSITE) "Area layanan" else "Area layanan (opsional)")
            FormTextField(s.area, vm::onArea, "Contoh: Bandung, Coblong")

            FieldLabel("Yang perlu disiapkan pemesan (opsional)")
            FormTextField(
                s.prepNote, vm::onPrepNote,
                "Contoh: buku paket, akses akun, foto ruangan, atau ukuran barang.",
                singleLine = false, minLines = 3, maxLength = 500,
            )

            // ---------- portofolio ----------
            FormSection("Portofolio (opsional)", "Contoh hasil kerjamu. Maks. ${ServiceFormViewModel.MAX_PHOTOS} foto.")
            Spacer(Modifier.height(12.dp))
            PortfolioPicker(
                urls = s.photoUrls,
                photos = s.photos,
                enabled = !busy,
                onAdd = vm::addPhotos,
                onRemove = vm::removePhoto,
                onRemoveUrl = vm::removePhotoUrl,
            )

            AgreementBox(
                s.agreed, vm::onAgree,
                "Saya sendiri yang mengerjakan jasa ini, tidak mencantumkan kontak pribadi, dan setuju pesanan serta " +
                    "pembayaran hanya lewat Serabut.in untuk kegiatan yang legal.",
            )

            s.progress?.let { Hint(it) }
            s.error?.let { Hint(it, error = true) }
        }
        val missing = vm.missing(s)
        BottomActionBar(
            note = missing?.let { "Lengkapi dulu: ${it.replaceFirstChar { c -> c.lowercase() }}" }
                ?: "Jasa bisa kamu ubah atau nonaktifkan kapan saja.",
            label = when {
                busy -> "Menyimpan..."
                s.isEdit -> "Simpan perubahan"
                else -> "Tayangkan jasa"
            },
            onClick = vm::save,
            enabled = !busy && missing == null,
        )
    }
}

/** Ringkasan di atas daftar paket: jumlah paket aktif + harga mulai. */
@Composable
private fun PackageSummary(s: ServiceFormState) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).clip(RoundedCornerShape(20.dp)).background(Sky50).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                SmallCaps("PAKET AKTIF")
                Text("${s.activeCount} dari ${s.packages.size}", style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                SmallCaps("HARGA MULAI")
                Text(
                    if (s.priceFrom > 0) formatRupiah(s.priceFrom) else "-",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Text(
            "Harga mulai dihitung otomatis dari paket aktif yang paling murah.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Satu paket: kepala (nomor, nama, harga, urutkan, buka/tutup) dan isian saat terbuka. */
@Composable
private fun PackageCard(index: Int, count: Int, p: PackageDraft, enabled: Boolean, vm: ServiceFormViewModel) {
    val shape = RoundedCornerShape(20.dp)
    val inset = 16.dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .padding(top = 12.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, if (p.expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { vm.toggleExpanded(p.key) }.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(32.dp).background(if (p.active) Sky50 else SurfaceMuted, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (p.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    p.name.ifBlank { "Paket ${index + 1}" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(if (p.price > 0) formatRupiah(p.price) else "Belum ada harga")
                        if (!p.active) append(" · disembunyikan")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { vm.movePackage(p.key, up = true) }, enabled = enabled && index > 0) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Naikkan paket")
            }
            IconButton(onClick = { vm.movePackage(p.key, up = false) }, enabled = enabled && index < count - 1) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Turunkan paket")
            }
            Icon(
                if (p.expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (p.expanded) "Tutup paket" else "Buka paket",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        if (!p.expanded) return@Column

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FieldLabel("Nama paket", inset)
        FormTextField(p.name, { vm.onPackageName(p.key, it) }, "Contoh: Dasar", maxLength = 40, inset = inset)
        FieldLabel("Deskripsi paket", inset)
        FormTextField(
            p.description, { vm.onPackageDescription(p.key, it) }, "Contoh: 4 kali pertemuan, 90 menit per pertemuan",
            singleLine = false, minLines = 2, maxLength = 300, inset = inset,
        )
        FieldLabel("Harga (Rp)", inset)
        FormTextField(
            p.priceInput, { vm.onPackagePrice(p.key, it) }, "50000",
            number = true, prefix = "Rp", inset = inset,
            helper = if (p.price > 0) formatRupiah(p.price) else "Minimal Rp10.000",
        )
        FieldLabel("Estimasi pengerjaan", inset)
        FormTextField(p.estimate, { vm.onPackageEstimate(p.key, it) }, "Contoh: 2 hari", inset = inset)
        FieldLabel("Jumlah revisi (opsional)", inset)
        FormTextField(p.revisionsInput, { vm.onPackageRevisions(p.key, it) }, "Contoh: 2", number = true, inset = inset)

        FieldLabel("Yang termasuk", inset)
        p.includes.forEachIndexed { i, item ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = inset).padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(item, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.removeInclude(p.key, i) }, enabled = enabled, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                }
            }
        }
        if (p.includes.size < ServiceFormViewModel.MAX_INCLUDES) {
            FormTextField(
                p.includeInput, { vm.onIncludeInput(p.key, it) }, "Contoh: Modul latihan soal",
                inset = inset,
                trailing = {
                    IconButton(onClick = { vm.addInclude(p.key) }, enabled = enabled && p.includeInput.isNotBlank()) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah poin")
                    }
                },
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled) { vm.onPackageActive(p.key, !p.active) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = p.active, onCheckedChange = { vm.onPackageActive(p.key, it) }, enabled = enabled)
                Text("Tampilkan paket ini", style = MaterialTheme.typography.bodyMedium)
            }
            if (count > 1) {
                TextButton(onClick = { vm.removePackage(p.key) }, enabled = enabled) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SmallCaps(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NoteBox(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 12.dp)
            .clip(RoundedCornerShape(14.dp)).background(SurfaceMuted).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Kolom abu-abu yang tidak bisa diketik (nilai dihitung otomatis). */
@Composable
private fun ReadOnlyField(text: String, placeholder: Boolean, helper: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(SurfaceMuted).padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (placeholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            helper,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Foto portofolio: yang sudah terunggah (URL) + yang baru dipilih (Uri), maks. 5, dengan kotak "Tambah". */
@Composable
private fun PortfolioPicker(
    urls: List<String>,
    photos: List<Uri>,
    enabled: Boolean,
    onAdd: (List<Uri>) -> Unit,
    onRemove: (Uri) -> Unit,
    onRemoveUrl: (String) -> Unit,
) {
    val max = ServiceFormViewModel.MAX_PHOTOS
    val total = urls.size + photos.size
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(max)) { onAdd(it) }
    LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(urls) { url ->
            Thumb(enabled, onRemove = { onRemoveUrl(url) }) { RemoteImage(url, Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))) }
        }
        items(photos) { uri ->
            Thumb(enabled, onRemove = { onRemove(uri) }) { UriImage(uri, Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))) }
        }
        if (total < max) {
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
                    Text("$total/$max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Thumb(enabled: Boolean, onRemove: () -> Unit, image: @Composable () -> Unit) {
    Box(Modifier.size(96.dp)) {
        image()
        Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                .clickable(enabled = enabled, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Close, contentDescription = "Hapus foto", tint = Color.White, modifier = Modifier.size(16.dp)) }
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
