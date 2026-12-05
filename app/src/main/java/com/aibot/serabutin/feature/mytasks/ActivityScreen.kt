package com.aibot.serabutin.feature.mytasks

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.feature.services.MyServicesViewModel
import com.aibot.serabutin.ui.theme.Sky50

/** Indeks pill "Perlu ditinjau" di daftar tugas yang kamu pasang. */
val REVIEW_FILTER = MyTasksSection.POSTED.filters.indexOfFirst { it.label == "Perlu ditinjau" }.coerceAtLeast(0)

/**
 * Tab Aktivitas: header, dua tombol aksi, lalu menu dikelompokkan per peran
 * (pemberi tugas, penggarap, lainnya). Tiap baris membuka daftar tugas yang sesuai.
 */
@Composable
fun ActivityScreen(
    onPostTask: () -> Unit,
    onOfferService: () -> Unit,
    onOpenMyServices: () -> Unit,
    onOpenServiceOrders: () -> Unit,
    onOpenSection: (MyTasksSection, Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVerification: () -> Unit,
    viewModel: MyTasksViewModel = viewModel(),
    services: MyServicesViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val myServices by services.state.collectAsState()
    val posted = state.posted.orEmpty()
    val all = (posted + state.working).distinctBy { it.id }
    val side = Modifier.padding(horizontal = ScreenPadding)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        PageHeader("Aktivitas")
        Text(
            "Tugas yang kamu pasang dan yang kamu kerjakan, di satu tempat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = side,
        )

        // ---------- dua tombol aksi ----------
        Row(side.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val h = Modifier.weight(1f).height(52.dp)
            val pad = PaddingValues(horizontal = 12.dp)
            Button(onClick = onPostTask, modifier = h, shape = RoundedCornerShape(16.dp), contentPadding = pad) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pasang tugas", maxLines = 1)
            }
            OutlinedButton(onClick = onOfferService, modifier = h, shape = RoundedCornerShape(16.dp), contentPadding = pad) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tawarkan jasa", maxLines = 1)
            }
        }

        GroupLabel("Sebagai pemberi tugas")
        MenuGroup {
            val toReview = posted.count { it.status == TaskStatus.SUBMITTED }
            MenuRow(
                Icons.Outlined.Inventory2,
                MyTasksSection.POSTED.title,
                if (toReview > 0) "$toReview hasil kerja menunggu persetujuanmu." else "Tugas yang kamu pasang dan cari penggarapnya.",
                onClick = { onOpenSection(MyTasksSection.POSTED, if (toReview > 0) REVIEW_FILTER else 0) },
                count = if (toReview > 0) toReview else posted.count { it.status !in FINISHED },
                highlight = toReview > 0,
            )
            RowDivider()
            MenuRow(
                Icons.Outlined.ShoppingBag, "Order jasa", "Jasa yang kamu pesan, plus pesanan yang masuk ke jasamu.",
                onClick = onOpenServiceOrders,
            )
        }

        GroupLabel("Sebagai penggarap")
        MenuGroup {
            MenuRow(
                Icons.Outlined.WorkOutline, MyTasksSection.WORKING.title, "Tugas yang kamu dapatkan dan sedang berjalan.",
                onClick = { onOpenSection(MyTasksSection.WORKING, 0) },
                count = state.working.count { it.status !in FINISHED },
            )
            RowDivider()
            MenuRow(
                Icons.Outlined.Storefront, "Jasa saya", "Jasa yang kamu tawarkan ke pengguna lain.",
                onClick = onOpenMyServices,
                count = myServices.list.orEmpty().count { it.active },
            )
        }

        GroupLabel("Lainnya")
        MenuGroup {
            MenuRow(
                Icons.Outlined.Gavel, MyTasksSection.DISPUTES.title, MyTasksSection.DISPUTES.subtitle,
                onClick = { onOpenSection(MyTasksSection.DISPUTES, 0) },
                count = all.count { it.status == TaskStatus.DISPUTED },
            )
            RowDivider()
            MenuRow(Icons.Outlined.Notifications, "Notifikasi", "Kabar terbaru soal tugas dan pembayaranmu.", onClick = onOpenNotifications)
            RowDivider()
            MenuRow(Icons.Outlined.VerifiedUser, "Verifikasi akun", "Naik level untuk membuka tugas tatap muka.", onClick = onOpenVerification)
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = ScreenPadding + 4.dp, end = ScreenPadding, top = 28.dp, bottom = 10.dp),
    )
}

/** Kotak putih bersudut 20 dengan garis tipis, berisi beberapa baris menu. */
@Composable
private fun MenuGroup(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .padding(horizontal = ScreenPadding)
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) { content() }
}

@Composable
private fun RowDivider() = Hairline(Modifier.padding(end = 16.dp), inset = 16.dp + 40.dp + 14.dp)

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    count: Int = 0,
    highlight: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconWell(icon, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (count > 0) {
            val bg = if (highlight) MaterialTheme.colorScheme.primary else Sky50
            val fg = if (highlight) Color.White else MaterialTheme.colorScheme.primary
            Box(
                Modifier.height(24.dp).background(bg, CircleShape).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (count > 99) "99+" else "$count", style = MaterialTheme.typography.labelMedium, color = fg) }
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}
