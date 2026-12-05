package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding

/** Daftar satu bagian Aktivitas (mis. "Tugas yang kamu pasang"), dibuka layar penuh dengan tombol Kembali. */
@Composable
fun MyTaskListScreen(
    section: MyTasksSection,
    onBack: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp)) { BackButton(onClick = onBack, label = "Aktivitas") }
        PageHeader(section.title)
        Text(
            section.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, bottom = 4.dp),
        )
        Box(Modifier.weight(1f)) {
            MyTasksContent(section = section, onOpenApplicants = onOpenApplicants, onOpenProgress = onOpenProgress)
        }
    }
}
