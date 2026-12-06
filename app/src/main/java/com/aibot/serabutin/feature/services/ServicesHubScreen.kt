package com.aibot.serabutin.feature.services

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.DetailHeader
import com.aibot.serabutin.core.designsystem.EmptyState
import com.aibot.serabutin.core.designsystem.FilterPills
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.TaskCard
import com.aibot.serabutin.domain.model.TaskStatus

const val HUB_ORDERS = 0
const val HUB_OFFERS = 1
const val HUB_LISTING = 2

/**
 * Halaman Jasa: tiga tab.
 * - Pesanan: jasa yang kamu pesan + pesanan yang masuk ke jasamu.
 * - Penawaran: permintaan penawaran custom (yang kamu kirim + yang masuk ke jasamu).
 * - Jasa saya: jasa yang kamu tawarkan.
 */
@Composable
fun ServicesHubScreen(
    initialTab: Int,
    onBack: () -> Unit,
    onFindServices: () -> Unit,
    onNewService: () -> Unit,
    onEditService: (String) -> Unit,
    onOpenService: (String) -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    onOpenOffer: (String) -> Unit,
    orders: ServiceOrdersViewModel = viewModel(),
    mine: MyServicesViewModel = viewModel(),
    offers: OffersViewModel = viewModel(),
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(HUB_ORDERS, HUB_LISTING)) }
    val o by orders.state.collectAsState()
    val m by mine.state.collectAsState()
    val of by offers.state.collectAsState()
    val list = o.orders

    Column(Modifier.fillMaxSize()) {
        if (tab != HUB_LISTING) {
            DetailHeader("Jasa", "Pesanan dan jasamu.", onBack, Icons.Outlined.Search, "Cari jasa", onFindServices)
        } else {
            DetailHeader("Jasa", "Pesanan dan jasamu.", onBack, Icons.Outlined.Add, "Tawarkan jasa", onNewService)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { FilterPills(listOf("Pesanan", "Penawaran", "Jasa saya"), tab, { tab = it }) }
            Text(
                when (tab) {
                    HUB_ORDERS -> "${list?.size ?: 0} pesanan"
                    HUB_OFFERS -> "${of.all?.size ?: 0} penawaran"
                    else -> "${m.list?.size ?: 0} jasa"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = ScreenPadding),
            )
        }
        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f)) {
            if (tab == HUB_LISTING) {
                MyServicesList(onNewService = onNewService, onEditService = onEditService, onOpenService = onOpenService, vm = mine)
            } else if (tab == HUB_OFFERS) {
                OffersList(onOpenOffer = onOpenOffer, onFindServices = onFindServices, vm = offers)
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    o.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = ScreenPadding)) } }
                    when {
                        list == null -> item {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                        list.isEmpty() -> item {
                            EmptyState(
                                Icons.Outlined.Inbox,
                                "Belum ada pesanan jasa",
                                "Jasa yang kamu pesan dan pesanan yang masuk ke jasamu bakal muncul di sini.",
                                actionIcon = Icons.Outlined.Search,
                                actionLabel = "Cari jasa",
                                onAction = onFindServices,
                            )
                        }
                        else -> {
                            item { Hairline(Modifier.padding(horizontal = ScreenPadding)) }
                            items(list, key = { (if (it.incoming) "in-" else "me-") + it.task.id }) { order ->
                                val t = order.task
                                Text(
                                    if (order.incoming) "Masuk ke jasamu" else "Kamu pesan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = ScreenPadding, top = 12.dp),
                                )
                                TaskCard(
                                    t,
                                    showStatus = true,
                                    onClick = {
                                        when {
                                            !order.incoming && t.status == TaskStatus.OPEN -> onOpenApplicants(t.id)
                                            !order.incoming && t.status == TaskStatus.DRAFT -> onOpenTask(t.id)
                                            !order.incoming -> onOpenProgress(t.id)
                                            t.workerId == orders.uid -> onOpenProgress(t.id)
                                            else -> onOpenTask(t.id)   // penyedia jasa melamar dari detail tugas
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
