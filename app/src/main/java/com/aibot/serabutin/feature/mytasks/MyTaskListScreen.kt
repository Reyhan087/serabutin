package com.aibot.serabutin.feature.mytasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.DetailHeader
import com.aibot.serabutin.core.designsystem.EmptyState
import com.aibot.serabutin.core.designsystem.FilterPills
import com.aibot.serabutin.core.designsystem.LabelRow

/**
 * Daftar satu bagian Aktivitas: header dengan tombol kembali dan aksi,
 * label STATUS + jumlah, pill status yang bisa digeser, lalu daftar atau keadaan kosong.
 */
@Composable
fun MyTaskListScreen(
    section: MyTasksSection,
    onBack: () -> Unit,
    onPostTask: () -> Unit,
    onFindTasks: () -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    initialFilter: Int = 0,
    viewModel: MyTasksViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    var pill by rememberSaveable { mutableIntStateOf(initialFilter.coerceIn(0, (section.filters.size - 1).coerceAtLeast(0))) }
    val all = state.tasksFor(section).orEmpty()
    val filter = section.filters.getOrNull(pill)
    val shown = all.count { filter?.statuses == null || it.status in filter.statuses }

    Column(Modifier.fillMaxSize()) {
        when (section) {
            MyTasksSection.POSTED -> DetailHeader(section.title, section.subtitle, onBack, Icons.Outlined.Add, "Pasang tugas", onPostTask)
            MyTasksSection.WORKING -> DetailHeader(section.title, section.subtitle, onBack, Icons.Outlined.Search, "Cari tugas", onFindTasks)
            MyTasksSection.DISPUTES -> DetailHeader(section.title, section.subtitle, onBack)
        }
        if (section.filters.isNotEmpty()) {
            LabelRow("Status", "$shown tugas")
            Spacer(Modifier.height(10.dp))
            FilterPills(
                options = section.filters.map { it.label },
                selected = pill,
                onSelect = { pill = it },
                counts = section.filters.map { f -> if (f.statuses == null) 0 else all.count { it.status in f.statuses } },
            )
            Spacer(Modifier.height(4.dp))
        }
        Box(Modifier.weight(1f)) {
            MyTasksContent(
                section = section,
                filter = filter,
                onOpenApplicants = onOpenApplicants,
                onOpenProgress = onOpenProgress,
                viewModel = viewModel,
                empty = {
                    val filtered = pill != 0
                    when (section) {
                        MyTasksSection.POSTED -> EmptyState(
                            Icons.Outlined.Inventory2,
                            if (filtered) "Tidak ada tugas di status ini" else "Belum ada tugas",
                            if (filtered) "Coba pilih status lain." else "Tugas yang kamu pasang bakal muncul di sini. Mulai dari tugas pertamamu.",
                            actionIcon = Icons.Outlined.Add,
                            actionLabel = if (filtered) null else "Pasang tugas",
                            onAction = onPostTask,
                        )
                        MyTasksSection.WORKING -> EmptyState(
                            Icons.Outlined.WorkOutline,
                            if (filtered) "Tidak ada tugas di status ini" else "Belum ada tugas yang kamu kerjakan",
                            if (filtered) "Coba pilih status lain." else "Lamar tugas di tab Cari. Tugas yang kamu dapatkan muncul di sini.",
                            actionIcon = Icons.Outlined.Search,
                            actionLabel = if (filtered) null else "Cari tugas",
                            onAction = onFindTasks,
                        )
                        MyTasksSection.DISPUTES -> EmptyState(
                            Icons.Outlined.Gavel,
                            "Tidak ada sengketa",
                            "Masalah yang kamu laporkan atau dilaporkan tentang tugasmu bakal muncul di sini.",
                        )
                    }
                },
            )
        }
    }
}
