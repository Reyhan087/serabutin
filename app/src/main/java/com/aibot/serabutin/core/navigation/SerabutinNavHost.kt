package com.aibot.serabutin.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import com.aibot.serabutin.feature.mytasks.MyTasksScreen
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
    NavHost(nav, startDestination = Routes.SPLASH, modifier = modifier) {
        composable(Routes.SPLASH) {
            SplashScreen(onDecided = { dest ->
                val route = when (dest) {
                    StartDestination.LOGIN -> Routes.LOGIN
                    StartDestination.COMPLETE_PROFILE -> Routes.COMPLETE_PROFILE
                    StartDestination.MAIN -> Routes.MAIN
                }
                nav.navigate(route) { popUpTo(Routes.SPLASH) { inclusive = true } }
            })
        }
        composable(Routes.LOGIN) {
            LoginScreen(onLoggedIn = { needsProfile ->
                nav.navigate(if (needsProfile) Routes.COMPLETE_PROFILE else Routes.MAIN) {
                    popUpTo(Routes.LOGIN) { inclusive = true }
                }
            })
        }
        composable(Routes.COMPLETE_PROFILE) {
            CompleteProfileScreen(onSaved = {
                nav.navigate(Routes.MAIN) { popUpTo(Routes.COMPLETE_PROFILE) { inclusive = true } }
            })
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
                onOpenVerification = { nav.navigate(Routes.VERIFICATION) },
                onOpenAdmin = { nav.navigate(Routes.ADMIN_HOME) },
                onOpenNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
                onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) },
                onLoggedOut = {
                    nav.navigate(Routes.LOGIN) { popUpTo(Routes.MAIN) { inclusive = true } }
                },
            )
        }
        composable(Routes.POST_TASK) {
            fun backTo(tab: String) {
                nav.previousBackStackEntry?.savedStateHandle?.set(KEY_OPEN_TAB, tab)
                nav.popBackStack()
            }
            PostTaskScreen(
                onClose = { nav.popBackStack() },
                onPosted = { backTo(Routes.MY_TASKS) },
                onGoToWallet = { backTo(Routes.WALLET) },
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
        composable(Routes.ADMIN_HOME) { AdminScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                onBack = { nav.popBackStack() },
                onOpenTask = { id -> nav.navigate(Routes.taskDetail(id)) },
            )
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: String)

private val TABS = listOf(
    Tab(Routes.HOME, "Beranda", "🏠"),
    Tab(Routes.MY_TASKS, "Tugas Saya", "📋"),
    Tab(Routes.WALLET, "Dompet", "💰"),
    Tab(Routes.PROFILE, "Profil", "👤"),
)

private const val KEY_OPEN_TAB = "openTab"

/** Layar utama dengan bottom bar. Tombol tengah "Pasang" membuka layar Pasang Tugas. */
@Composable
private fun MainScreen(
    openTab: String?,
    onTabOpened: () -> Unit,
    onPostTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenApplicants: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    onOpenVerification: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenNotifications: () -> Unit,
    onEditProfile: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val tabNav = rememberNavController()
    LaunchedEffect(openTab) {
        if (openTab != null) {
            tabNav.navigateToTab(openTab)
            onTabOpened()
        }
    }
    Scaffold(bottomBar = { BottomBar(tabNav, onPostTask) }) { padding ->
        NavHost(tabNav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                TaskFeedScreen(
                    onOpenTask = onOpenTask,
                    onOpenNotifications = onOpenNotifications,
                    onOpenWallet = { tabNav.navigateToTab(Routes.WALLET) },
                    onPostTask = onPostTask,
                    onOpenProfile = { tabNav.navigateToTab(Routes.PROFILE) },
                )
            }
            composable(Routes.MY_TASKS) {
                MyTasksScreen(
                    onPostTask = onPostTask,
                    onOpenApplicants = onOpenApplicants,
                    onOpenProgress = onOpenProgress,
                )
            }
            composable(Routes.WALLET) { WalletScreen() }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onLoggedOut = onLoggedOut,
                    onOpenVerification = onOpenVerification,
                    onOpenAdmin = onOpenAdmin,
                    onEditProfile = onEditProfile,
                )
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun BottomBar(nav: NavHostController, onPostTask: () -> Unit) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
        TABS.forEachIndexed { index, tab ->
            if (index == 2) {
                // Tombol tengah: Pasang Tugas (layar penuh, bukan tab)
                NavigationBarItem(
                    selected = false,
                    onClick = onPostTask,
                    icon = { Text("➕") },
                    label = { Text("Pasang") },
                    colors = itemColors,
                )
            }
            NavigationBarItem(
                selected = current == tab.route,
                onClick = { nav.navigateToTab(tab.route) },
                icon = { Text(tab.icon) },
                label = { Text(tab.label, fontWeight = if (current == tab.route) FontWeight.Bold else null) },
                colors = itemColors,
            )
        }
    }
}
