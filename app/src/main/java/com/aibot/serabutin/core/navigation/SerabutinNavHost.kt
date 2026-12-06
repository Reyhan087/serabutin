package com.aibot.serabutin.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aibot.serabutin.feature.admin.AdminScreen
import com.aibot.serabutin.feature.auth.CompleteProfileScreen
import com.aibot.serabutin.feature.auth.LoginScreen
import com.aibot.serabutin.feature.auth.SplashScreen
import com.aibot.serabutin.feature.auth.StartDestination
import com.aibot.serabutin.feature.mytasks.ActivityScreen
import com.aibot.serabutin.feature.create.CreateChooserScreen
import com.aibot.serabutin.feature.services.HUB_LISTING
import com.aibot.serabutin.feature.services.HUB_ORDERS
import com.aibot.serabutin.feature.services.ServicesHubScreen
import com.aibot.serabutin.feature.services.RequestOfferScreen
import com.aibot.serabutin.feature.services.OfferDetailScreen
import com.aibot.serabutin.feature.services.HUB_OFFERS
import com.aibot.serabutin.feature.services.ServiceDetailScreen
import com.aibot.serabutin.feature.services.ServiceFormScreen
import com.aibot.serabutin.feature.mytasks.MyTaskListScreen
import com.aibot.serabutin.feature.mytasks.MyTasksSection
import com.aibot.serabutin.feature.mytasks.TasksRequest
import com.aibot.serabutin.feature.mytasks.TasksScreen
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aibot.serabutin.feature.notifications.NotificationsScreen
import com.aibot.serabutin.feature.posttask.ApplicantsScreen
import com.aibot.serabutin.feature.posttask.PostTaskScreen
import com.aibot.serabutin.feature.profile.EditProfileScreen
import com.aibot.serabutin.feature.profile.ProfileScreen
import com.aibot.serabutin.feature.proof.SubmitProofScreen
import com.aibot.serabutin.feature.review.TaskProgressScreen
import com.aibot.serabutin.feature.safemode.SafeModeScreen
import com.aibot.serabutin.feature.taskfeed.TaskDetailScreen
import com.aibot.serabutin.feature.taskfeed.TaskFeedScreen
import com.aibot.serabutin.feature.verification.VerificationScreen
import com.aibot.serabutin.feature.wallet.WalletScreen

/** Navigasi utama: Splash -> Masuk/Daftar -> Lengkapi Profil -> Main (bottom bar). */
@Composable
fun SerabutinNavHost(modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    // Kembali ke layar utama lalu buka tab tertentu (mis. Cari dari halaman daftar).
    fun backToMainTab(tab: String) {
        runCatching { nav.getBackStackEntry(Routes.MAIN).savedStateHandle[KEY_OPEN_TAB] = tab }
        nav.popBackStack(Routes.MAIN, inclusive = false)
    }
    // Transisi singkat dan halus (DESIGN.md): layar baru masuk sedikit dari kanan sambil memudar.
    NavHost(
        nav,
        startDestination = Routes.SPLASH,
        modifier = modifier,
        enterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 12 } },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { it / 12 } },
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(onDecided = { dest ->
                nav.navigate(dest.route) { popUpTo(Routes.SPLASH) { inclusive = true } }
            })
        }
        composable(Routes.LOGIN) {
            LoginScreen(onLoggedIn = { dest ->
                nav.navigate(dest.route) { popUpTo(Routes.LOGIN) { inclusive = true } }
            })
        }
        composable(Routes.COMPLETE_PROFILE) {
            CompleteProfileScreen(
                onSaved = { nav.navigate(Routes.MAIN) { popUpTo(Routes.COMPLETE_PROFILE) { inclusive = true } } },
                onSignedOut = { nav.navigate(Routes.LOGIN) { popUpTo(Routes.COMPLETE_PROFILE) { inclusive = true } } },
            )
        }
        composable(Routes.MAIN) { entry ->
            // Tab yang diminta dibuka setelah kembali dari layar lain (mis. Tugas Saya setelah terbit)
            val openTab by entry.savedStateHandle.getStateFlow<String?>(KEY_OPEN_TAB, null).collectAsState()
            MainScreen(
                openTab = openTab,
                onTabOpened = { entry.savedStateHandle[KEY_OPEN_TAB] = null },
                onPostTask = { nav.navigate(Routes.POST_TASK) },
                onOpenTask = { id -> nav.navigate(Routes.taskDetail(id)) },
                onOpenApplicants = { id -> nav.navigate(Routes.applicants(id)) },
                onOpenProgress = { id -> nav.navigate(Routes.progress(id)) },
                onOpenNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
                onOpenProfile = { nav.navigate(Routes.PROFILE) },
                onOpenSection = { section, filter -> nav.navigate(Routes.myList(section.name, filter)) },
                onOpenVerification = { nav.navigate(Routes.VERIFICATION) },
                onOfferService = { nav.navigate(Routes.serviceForm()) },
                onOpenMyServices = { nav.navigate(Routes.servicesHub(HUB_LISTING)) },
                onOpenServiceOrders = { nav.navigate(Routes.servicesHub(HUB_ORDERS)) },
                onOpenService = { id -> nav.navigate(Routes.serviceDetail(id)) },
            )
        }
        composable(
            Routes.SERVICES_HUB,
            arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = HUB_ORDERS }),
        ) { entry ->
            ServicesHubScreen(
                initialTab = entry.arguments?.getInt("tab") ?: HUB_ORDERS,
                onBack = { nav.popBackStack() },
                onFindServices = { backToMainTab(Routes.BROWSE_SERVICES) },
                onNewService = { nav.navigate(Routes.serviceForm()) },
                onEditService = { id -> nav.navigate(Routes.serviceForm(id)) },
                onOpenService = { id -> nav.navigate(Routes.serviceDetail(id)) },
                onOpenTask = { id -> nav.navigate(Routes.taskDetail(id)) },
                onOpenApplicants = { id -> nav.navigate(Routes.applicants(id)) },
                onOpenProgress = { id -> nav.navigate(Routes.progress(id)) },
                onOpenOffer = { id -> nav.navigate(Routes.offerDetail(id)) },
            )
        }
        composable(
            Routes.SERVICE_FORM,
            arguments = listOf(navArgument("serviceId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) {
            ServiceFormScreen(
                onBack = { nav.popBackStack() },
                onSaved = {
                    // Setelah disimpan: tampilkan Jasa saya (tanpa menumpuk formulir di belakang)
                    nav.popBackStack()
                    if (nav.currentDestination?.route == Routes.MAIN) nav.navigate(Routes.servicesHub(HUB_LISTING))
                },
                onPostTask = { nav.navigate(Routes.POST_TASK) { popUpTo(Routes.SERVICE_FORM) { inclusive = true } } },
            )
        }
        composable(
            Routes.SERVICE_DETAIL,
            arguments = listOf(navArgument("serviceId") { type = NavType.StringType }),
        ) {
            ServiceDetailScreen(
                onBack = { nav.popBackStack() },
                onOrder = { id, pkg -> nav.navigate(Routes.orderService(id, pkg)) },
                onEdit = { id -> nav.navigate(Routes.serviceForm(id)) },
                onRequestOffer = { id -> nav.navigate(Routes.offerRequest(id)) },
            )
        }
        composable(
            Routes.OFFER_REQUEST,
            arguments = listOf(navArgument("serviceId") { type = NavType.StringType }),
        ) {
            RequestOfferScreen(
                onBack = { nav.popBackStack() },
                // Setelah terkirim: tampilkan tab Penawaran supaya pemesan bisa memantau balasannya.
                onSent = { nav.navigate(Routes.servicesHub(HUB_OFFERS)) { popUpTo(Routes.OFFER_REQUEST) { inclusive = true } } },
            )
        }
        composable(
            Routes.OFFER_DETAIL,
            arguments = listOf(navArgument("offerId") { type = NavType.StringType }),
        ) {
            OfferDetailScreen(
                onBack = { nav.popBackStack() },
                onAccept = { sid, oid -> nav.navigate(Routes.orderOffer(sid, oid)) },
                onOpenService = { id -> nav.navigate(Routes.serviceDetail(id)) },
            )
        }
        composable(
            Routes.MY_LIST,
            arguments = listOf(
                navArgument("section") { type = NavType.StringType },
                navArgument("filter") { type = NavType.IntType; defaultValue = 0 },
            ),
        ) { entry ->
            val section = entry.arguments?.getString("section")
                ?.let { name -> MyTasksSection.entries.firstOrNull { it.name == name } }
                ?: MyTasksSection.POSTED
            MyTaskListScreen(
                section = section,
                initialFilter = entry.arguments?.getInt("filter") ?: 0,
                onBack = { nav.popBackStack() },
                onPostTask = { nav.navigate(Routes.POST_TASK) },
                onFindTasks = { backToMainTab(Routes.BROWSE) },
                onOpenApplicants = { id -> nav.navigate(Routes.applicants(id)) },
                onOpenProgress = { id -> nav.navigate(Routes.progress(id)) },
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onBack = { nav.popBackStack() },
                onLoggedOut = {
                    nav.navigate(Routes.LOGIN) { popUpTo(Routes.MAIN) { inclusive = true } }
                },
                onOpenVerification = { nav.navigate(Routes.VERIFICATION) },
                onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) },
            )
        }
        composable(
            Routes.POST_TASK_PATTERN,
            arguments = listOf(
                navArgument("serviceId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("pkg") { type = NavType.IntType; defaultValue = 0 },
                navArgument("offerId") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) {
            // Tab yang dibuka saat kembali ke layar utama (bisa datang dari Beranda atau dari detail jasa).
            fun openTabOnMain(tab: String) =
                runCatching { nav.getBackStackEntry(Routes.MAIN).savedStateHandle[KEY_OPEN_TAB] = tab }
            fun backTo(tab: String) {
                openTabOnMain(tab)
                nav.popBackStack(Routes.MAIN, inclusive = false)
            }
            PostTaskScreen(
                onClose = { nav.popBackStack() },
                onPosted = {
                    // Setelah terbit: tab Aktivitas di belakang, langsung tampilkan "Tugas yang kamu pasang".
                    openTabOnMain(Routes.MY_TASKS)
                    nav.navigate(Routes.myList(MyTasksSection.POSTED.name)) {
                        popUpTo(Routes.MAIN) { inclusive = false }
                    }
                },
                onGoToWallet = { backTo(Routes.WALLET) },
                onOfferService = { nav.navigate(Routes.serviceForm()) { popUpTo(Routes.POST_TASK_PATTERN) { inclusive = true } } },
            )
        }
        composable(
            Routes.TASK_DETAIL,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) {
            TaskDetailScreen(
                onBack = { nav.popBackStack() },
                onOpenApplicants = { id -> nav.navigate(Routes.applicants(id)) },
                onOpenProgress = { id -> nav.navigate(Routes.progress(id)) },
            )
        }
        composable(
            Routes.APPLICANTS,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) {
            ApplicantsScreen(onBack = { nav.popBackStack() })
        }
        composable(
            Routes.PROGRESS,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) {
            TaskProgressScreen(
                onBack = { nav.popBackStack() },
                onSubmitProof = { id -> nav.navigate(Routes.submitProof(id)) },
                onOpenSafeMode = { id -> nav.navigate(Routes.safeMode(id)) },
            )
        }
        composable(
            Routes.SAFE_MODE,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) {
            SafeModeScreen(
                onBack = { nav.popBackStack() },
                onSubmitProof = { id -> nav.navigate(Routes.submitProof(id)) },
            )
        }
        composable(
            Routes.SUBMIT_PROOF,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) {
            SubmitProofScreen(onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
        }
        composable(Routes.VERIFICATION) { VerificationScreen(onBack = { nav.popBackStack() }) }
        // Konsol admin: layar tersendiri, admin tidak masuk ke app pengguna.
        composable(Routes.ADMIN_HOME) {
            AdminScreen(onSignedOut = {
                nav.navigate(Routes.LOGIN) { popUpTo(Routes.ADMIN_HOME) { inclusive = true } }
            })
        }
        composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                onBack = { nav.popBackStack() },
                onOpenTask = { id -> nav.navigate(Routes.taskDetail(id)) },
            )
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val iconSelected: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Beranda", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.BROWSE, "Cari", Icons.Outlined.Search, Icons.Filled.Search),
    Tab(Routes.MY_TASKS, "Aktivitas", Icons.AutoMirrored.Outlined.Assignment, Icons.AutoMirrored.Filled.Assignment),
    Tab(Routes.WALLET, "Dompet", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
)

private const val KEY_OPEN_TAB = "openTab"

private val StartDestination.route: String
    get() = when (this) {
        StartDestination.LOGIN -> Routes.LOGIN
        StartDestination.COMPLETE_PROFILE -> Routes.COMPLETE_PROFILE
        StartDestination.MAIN -> Routes.MAIN
        StartDestination.ADMIN -> Routes.ADMIN_HOME
    }

/** Layar utama dengan bottom bar. Tombol tengah "Pasang" membuka layar Pasang Tugas. */
@Composable
private fun MainScreen(
    openTab: String?,
    onTabOpened: () -> Unit,
    onPostTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSection: (MyTasksSection, Int) -> Unit,
    onOpenVerification: () -> Unit,
    onOfferService: () -> Unit,
    onOpenMyServices: () -> Unit,
    onOpenServiceOrders: () -> Unit,
    onOpenService: (String) -> Unit,
) {
    val tabNav = rememberNavController()
    // Permintaan untuk tab Cari (kategori dari Beranda); dikosongkan setelah ditangani.
    var tasksRequest by remember { mutableStateOf<TasksRequest?>(null) }
    LaunchedEffect(openTab) {
        if (openTab != null) {
            if (openTab == Routes.BROWSE_SERVICES) {
                tasksRequest = TasksRequest(segment = 1)
                tabNav.navigateToTab(Routes.BROWSE)
            } else {
                tabNav.navigateToTab(openTab)
            }
            onTabOpened()
        }
    }
    Scaffold(bottomBar = { BottomBar(tabNav) }, containerColor = Color.Transparent) { padding ->
        // Pindah tab: hanya memudar cepat, tanpa geser.
        NavHost(
            tabNav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(160)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(160)) },
            popExitTransition = { fadeOut(tween(120)) },
        ) {
            composable(Routes.HOME) {
                TaskFeedScreen(
                    onOpenTask = onOpenTask,
                    onOpenNotifications = onOpenNotifications,
                    onOpenWallet = { tabNav.navigateToTab(Routes.WALLET) },
                    onPostTask = onPostTask,
                    onOpenProfile = onOpenProfile,
                    onOpenCategory = { c ->
                        tasksRequest = TasksRequest(category = c)
                        tabNav.navigateToTab(Routes.BROWSE)
                    },
                    onSeeAllCategories = {
                        tasksRequest = TasksRequest(allCategories = true)
                        tabNav.navigateToTab(Routes.BROWSE)
                    },
                    onOpenBrowse = { seg ->
                        tasksRequest = TasksRequest(segment = seg)
                        tabNav.navigateToTab(Routes.BROWSE)
                    },
                    onOpenService = onOpenService,
                )
            }
            composable(Routes.BROWSE) {
                TasksScreen(
                    request = tasksRequest,
                    onRequestHandled = { tasksRequest = null },
                    onOpenTask = onOpenTask,
                    onOpenService = onOpenService,
                )
            }
            composable(Routes.MY_TASKS) {
                ActivityScreen(
                    onPostTask = onPostTask,
                    onOfferService = onOfferService,
                    onOpenMyServices = onOpenMyServices,
                    onOpenServiceOrders = onOpenServiceOrders,
                    onOpenSection = onOpenSection,
                    onOpenNotifications = onOpenNotifications,
                    onOpenVerification = onOpenVerification,
                )
            }
            composable(Routes.WALLET) { WalletScreen() }
            composable(Routes.CREATE) { CreateChooserScreen(onPostTask = onPostTask, onOfferService = onOfferService) }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * Bottom navigation: Beranda · Cari · [Pasang] · Aktivitas · Dompet; putih, garis tipis di atas.
 * FAB berupa lingkaran 50dp berwarna primary, hanya sedikit terangkat agar tetap menyatu dengan bar.
 * Bar sengaja tidak memakai Surface (yang memotong isi) supaya FAB yang terangkat tidak terpotong.
 */
@Composable
private fun BottomBar(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            TABS.forEachIndexed { index, tab ->
                if (index == 2) PostFab(selected = current == Routes.CREATE) { nav.navigateToTab(Routes.CREATE) }
                val selected = current == tab.route
                val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                NavItem(label = tab.label, onClick = { nav.navigateToTab(tab.route) }, color = color) {
                    Icon(if (selected) tab.iconSelected else tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun RowScope.PostFab(selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.weight(1f).fillMaxHeight()) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-8).dp)
                .size(44.dp)
                .semantics { contentDescription = "Buat tugas atau jasa" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            "Buat",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 38.dp),
        )
    }
}

@Composable
private fun RowScope.NavItem(label: String, onClick: () -> Unit, color: Color, icon: @Composable () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}
