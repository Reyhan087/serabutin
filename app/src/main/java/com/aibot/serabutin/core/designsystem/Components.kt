package com.aibot.serabutin.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.domain.model.TaskStatus

// Komponen bersama. Tema (warna, tipografi) tetap di ui/theme bawaan template.

@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
    AssistChip(onClick = {}, label = { Text("L$level") }, modifier = modifier)
}

@Composable
fun StatusChip(status: TaskStatus, modifier: Modifier = Modifier) {
    AssistChip(onClick = {}, label = { Text(status.label) }, modifier = modifier.padding(end = 4.dp))
}
