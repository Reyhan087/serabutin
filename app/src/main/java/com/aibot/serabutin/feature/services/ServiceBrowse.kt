package com.aibot.serabutin.feature.services

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SearchBar
import com.aibot.serabutin.core.designsystem.categoryShortName

/** Segmen "Jasa" di tab Cari: cari jasa yang ditawarkan penggarap, saring per kategori. */
@Composable
fun ServiceBrowse(onOpenService: (String) -> Unit, vm: ServiceListViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val side = Modifier.padding(horizontal = ScreenPadding)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { SearchBar(state.query, vm::setQuery, side, placeholder = "Cari jasa, keahlian, atau kota") }
        item {
            val tabs = listOf<String?>(null) + vm.config.categories
            LazyRow(
                contentPadding = PaddingValues(horizontal = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                items(tabs, key = { it ?: "__all" }) { c ->
                    val sel = state.category == c
                    Column(
                        Modifier.clickable { vm.setCategory(c) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            c?.let(::categoryShortName) ?: "Semua",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (sel) FontWeight.SemiBold else null,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier.width(24.dp).height(3.dp)
                                .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
                        )
                    }
                }
            }
        }
        val list = state.filtered
        item {
            Text(
                "${list?.size ?: 0} jasa tersedia",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = side.padding(top = 16.dp, bottom = 4.dp),
            )
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = side) } }
        when {
            list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            list.isEmpty() -> item {
                Text(
                    if (state.query.isNotBlank() || state.category != null) "Tidak ada jasa yang cocok. Coba kata lain atau kategori lain."
                    else "Belum ada jasa yang ditawarkan. Jadilah yang pertama lewat tab Aktivitas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = side.padding(vertical = 4.dp),
                )
            }
            else -> {
                item { Hairline(side) }
                items(list, key = { it.id }) { s ->
                    ServiceRow(s, onClick = { onOpenService(s.id) }, showDivider = s.id != list.last().id)
                }
            }
        }
    }
}
