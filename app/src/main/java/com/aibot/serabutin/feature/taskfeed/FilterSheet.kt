package com.aibot.serabutin.feature.taskfeed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.categoryStyle
import com.aibot.serabutin.domain.model.TaskType
import kotlinx.coroutines.launch

/**
 * Bottom sheet Filter Beranda. Hanya memuat filter yang memang ada di app:
 * kategori (dari AppConfig.categories) dan jenis tugas (Online / Tatap muka).
 * Pilihan disimpan sebagai draf; baru diterapkan saat "Tampilkan Hasil" ditekan.
 * Karena draf dibuat dari filter yang sedang aktif, pilihan tetap terlihat saat sheet dibuka lagi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    categories: List<String>,
    category: String?,
    type: TaskType?,
    onApply: (String?, TaskType?) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Filter tugas",
    typeLabel: String = "Jenis tugas",
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var draftCategory by remember { mutableStateOf(category) }
    var draftType by remember { mutableStateOf(type) }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    fun close(after: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { after() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
            // ---------- header (tetap di atas) ----------
            Row(
                Modifier.fillMaxWidth().padding(start = ScreenPadding, end = 12.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { draftCategory = null; draftType = null }) { Text("Reset") }
                Spacer(Modifier.size(4.dp))
                Surface(
                    onClick = { close(onDismiss) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup", modifier = Modifier.size(20.dp))
                    }
                }
            }

            // ---------- isi (bisa di-scroll) ----------
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ScreenPadding),
            ) {
                SectionLabel("Kategori")
                // "Semua" bukan kategori baru: artinya tanpa filter kategori.
                val options: List<Pair<String?, ImageVector>> =
                    listOf<Pair<String?, ImageVector>>(null to Icons.Outlined.GridView) + categories.map { it to categoryStyle(it).icon }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (c, icon) ->
                                CategoryOption(
                                    label = c ?: "Semua",
                                    icon = icon,
                                    selected = draftCategory == c,
                                    onClick = { draftCategory = c },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                SectionLabel(typeLabel, top = 24.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<Pair<String, TaskType?>>("Semua" to null, "Online" to TaskType.ONLINE, "Tatap muka" to TaskType.ONSITE)
                        .forEach { (label, t) -> PillOption(label, selected = draftType == t, onClick = { draftType = t }) }
                }
                Spacer(Modifier.height(24.dp))
            }

            // ---------- footer (tetap di bawah) ----------
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Button(
                onClick = { close { onApply(draftCategory, draftType) } },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding, vertical = 12.dp)
                    .height(56.dp),
            ) { Text("Lihat hasil", style = MaterialTheme.typography.titleSmall) }
        }
    }
}

@Composable
private fun SectionLabel(text: String, top: androidx.compose.ui.unit.Dp = 8.dp) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = top, bottom = 12.dp),
    )
}

/** Pilihan kategori: kotak membulat, ikon di kiri, garis + aksen primary saat dipilih. */
@Composable
private fun CategoryOption(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.5.dp, primary) else null,
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Medium else null,
                maxLines = 2,
            )
        }
    }
}

/** Pilihan berbentuk pill: aktif primary, tidak aktif surface. */
@Composable
private fun PillOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
