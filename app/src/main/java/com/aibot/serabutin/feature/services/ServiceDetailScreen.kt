package com.aibot.serabutin.feature.services

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.aibot.serabutin.core.designsystem.RemoteImage
import com.aibot.serabutin.domain.model.ServicePackage
import com.aibot.serabutin.ui.theme.Sky50
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.util.formatRupiah
import com.aibot.serabutin.domain.rules.LevelRules
import com.aibot.serabutin.feature.profile.Avatar
import java.util.Locale

/** Detail jasa. Pemesan menekan "Pesan jasa" untuk memasang tugas berisi data jasa ini. */
@Composable
fun ServiceDetailScreen(
    onBack: () -> Unit,
    onOrder: (serviceId: String, packageIndex: Int) -> Unit,
    onEdit: (String) -> Unit,
    vm: ServiceDetailViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val s = state.service
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val side = Modifier.padding(horizontal = ScreenPadding)

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp)) { BackButton(onClick = onBack) }
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            s == null -> Text("Jasa ini tidak tersedia lagi.", modifier = side.padding(top = 16.dp))
            else -> {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(s.title, style = MaterialTheme.typography.headlineSmall, modifier = side.padding(top = 8.dp))
                    Column(side, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconText(Icons.Outlined.Category, s.category)
                        IconText(Icons.Outlined.LocationOn, s.place())
                        IconText(Icons.Outlined.Payments, "Mulai dari ${formatRupiah(s.priceFrom)}")
                    }
                    if (!s.active) {
                        Text(
                            "Jasa ini sedang nonaktif dan tidak muncul di pencarian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = side,
                        )
                    }

                    // ---------- penyedia jasa ----------
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        side.fillMaxWidth().padding(top = 8.dp).clip(shape).background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val owner = state.owner
                        Avatar(name = s.ownerName, photoUrl = owner?.photoUrl ?: s.ownerPhotoUrl, size = 44)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(s.ownerName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (owner != null) {
                                val rating = if (owner.ratingCount == 0L) "Belum ada ulasan"
                                else String.format(Locale("id", "ID"), "%.1f (%d ulasan)", owner.ratingSum.toDouble() / owner.ratingCount, owner.ratingCount)
                                IconText(Icons.Outlined.Star, "$rating · ${owner.tasksCompleted} tugas selesai")
                            }
                        }
                        LevelBadge(owner?.let { LevelRules.displayLevel(it) } ?: s.ownerLevel)
                    }

                    Text("Tentang jasa ini", style = MaterialTheme.typography.titleMedium, modifier = side.padding(top = 8.dp))
                    Text(s.description, style = MaterialTheme.typography.bodyMedium, modifier = side)

                    // ---------- paket ----------
                    val packages = s.activePackages
                    if (packages.isNotEmpty()) {
                        Text("Pilih paket", style = MaterialTheme.typography.titleMedium, modifier = side.padding(top = 8.dp))
                        packages.forEachIndexed { i, p ->
                            PackageOption(p, selected = selected == i, onClick = { selected = i }, modifier = side)
                        }
                    }

                    if (s.prepNote.isNotBlank()) {
                        Text("Yang perlu kamu siapkan", style = MaterialTheme.typography.titleMedium, modifier = side.padding(top = 8.dp))
                        Text(s.prepNote, style = MaterialTheme.typography.bodyMedium, modifier = side)
                    }

                    if (s.photoUrls.isNotEmpty()) {
                        Text("Portofolio", style = MaterialTheme.typography.titleMedium, modifier = side.padding(top = 8.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(s.photoUrls) { url ->
                                RemoteImage(url, Modifier.size(140.dp).clip(RoundedCornerShape(16.dp)))
                            }
                        }
                    }

                    if (s.briefQuestions.isNotEmpty() && !state.isMine) {
                        Text(
                            "Penyedia jasa punya ${s.briefQuestions.size} pertanyaan singkat yang perlu kamu jawab saat memesan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = side.padding(top = 4.dp),
                        )
                    }
                    Text(
                        "Saat memesan, kamu memasang tugas berisi paket ini. Penyedia jasa mendapat notifikasi, lalu melamar tugasmu. " +
                            "Bayaran ditahan aman sampai kamu menyetujui hasilnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = side.padding(top = 4.dp),
                    )
                }
                val btn = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp).height(48.dp)
                if (state.isMine) {
                    OutlinedButton(onClick = { onEdit(s.id) }, shape = CircleShape, modifier = btn) { Text("Ubah jasa") }
                } else {
                    val pkg = s.activePackages.getOrNull(selected)
                    Button(onClick = { onOrder(s.id, selected) }, enabled = s.active, shape = CircleShape, modifier = btn) {
                        Text(if (pkg != null) "Pesan ${pkg.name} · ${formatRupiah(pkg.price)}" else "Pesan jasa", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Kartu paket yang bisa dipilih pemesan. */
@Composable
private fun PackageOption(p: ServicePackage, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Sky50 else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text(p.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(formatRupiah(p.price), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        if (p.description.isNotBlank()) {
            Text(p.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val meta = listOfNotNull(
            p.estimate.takeIf { it.isNotBlank() }?.let { "Estimasi $it" },
            p.revisions?.let { "$it kali revisi" },
        ).joinToString(" · ")
        if (meta.isNotEmpty()) IconText(Icons.Outlined.Schedule, meta)
        p.includes.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(item, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
