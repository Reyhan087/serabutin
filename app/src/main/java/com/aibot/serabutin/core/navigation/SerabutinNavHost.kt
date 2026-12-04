package com.aibot.serabutin.core.navigation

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
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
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

private data class Tab(val route: String, val label: String, val icon: ImageVector, val iconSelected: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Beranda", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab(Routes.MY_TASKS, "Tugas", Icons.AutoMirrored.Outlined.Assignment, Icons.AutoMirrored.Rounded.Assignment),
    Tab(Routes.WALLET, "Dompet", Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
    Tab(Routes.PROFILE, "Profil", Icons.Outlined.Person, Icons.Rounded.Person),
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

/** Bottom bar bersih: latar putih, garis tipis di atas, item terpilih diberi kapsul biru muda. */
@Composable
private fun BottomBar(nav: NavHostController, onPostTask: () -> Unit) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Surface(color = Color.White) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TABS.forEachIndexed { index, tab ->
                    if (index == 2) {
                        // Tombol tengah: Pasang Tugas (layar penuh, bukan tab)
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = onPostTask,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Pasang tugas", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                    val selected = current == tab.route
                    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                            .clickable { nav.navigateToTab(tab.route) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(if (selected) tab.iconSelected else tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                            fontWeight = if (selected) FontWeight.SemiBold else null,
                        )
                    }
                }
            }
        }
    }
}
