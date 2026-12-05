package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding

/**
 * Tab Aktivitas: semua urusan yang sedang berjalan, dikelompokkan per peran
 * (sebagai pemberi tugas dan sebagai penggarap). Isi daftarnya memakai MyTasksContent.
 */
@Composable
fun ActivityScreen(
    onPostTask: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PageHeader("Aktivitas") {
            TextButton(onClick = onPostTask) { IconLabel(Icons.Outlined.Add, "Pasang tugas") }
        }
        Text(
            "Tugas yang kamu pasang dan yang kamu kerjakan, di satu tempat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, bottom = 4.dp),
        )
        Box(Modifier.weight(1f)) {
            MyTasksContent(onOpenApplicants = onOpenApplicants, onOpenProgress = onOpenProgress)
        }
    }
}
