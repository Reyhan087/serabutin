package com.aibot.serabutin.feature.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.ui.theme.Amber40
import com.aibot.serabutin.ui.theme.Amber90
import com.aibot.serabutin.ui.theme.Sky50

/** Dibuka dari tombol + di bawah: pilih Pasang tugas atau Tawarkan jasa. */
@Composable
fun CreateChooserScreen(onPostTask: () -> Unit, onOfferService: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        PageHeader("Mau bikin apa?")
        Text(
            "Dua jalur yang berbeda. Pilih yang sesuai kebutuhanmu sekarang.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )
        Spacer(Modifier.height(20.dp))
        ChoiceCard(
            icon = Icons.AutoMirrored.Outlined.Assignment,
            iconBg = Sky50,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "Pasang tugas",
            text = "Butuh orang untuk mengerjakan sesuatu? Pasang tugas, lalu pilih penggarap yang melamar.",
            example = "Contoh: antar paket, bersihkan AC, desain logo.",
            onClick = onPostTask,
        )
        Spacer(Modifier.height(12.dp))
        ChoiceCard(
            icon = Icons.Outlined.Storefront,
            iconBg = Amber90,
            iconTint = Amber40,
            title = "Tawarkan jasa",
            text = "Punya keahlian atau waktu luang? Buat jasa supaya orang bisa langsung memesanmu.",
            example = "Contoh: jasa desain, bersih-bersih, les privat.",
            onClick = onOfferService,
        )
        Text(
            "Bisa dua-duanya. Banyak penggarap yang juga memasang tugas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 20.dp),
        )
    }
}

@Composable
private fun ChoiceCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    text: String,
    example: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .padding(horizontal = ScreenPadding)
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(48.dp).background(iconBg, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Mulai", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}
