package com.aibot.serabutin.feature.profile

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import com.aibot.serabutin.core.designsystem.BackdropStyle
import com.aibot.serabutin.core.designsystem.UseBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.aibot.serabutin.core.designsystem.Hairline
import com.aibot.serabutin.core.designsystem.IconWell
import com.aibot.serabutin.core.designsystem.ListRow
import com.aibot.serabutin.core.designsystem.BackButton
import com.aibot.serabutin.core.designsystem.PageHeader
import com.aibot.serabutin.core.designsystem.ScreenPadding
import com.aibot.serabutin.core.designsystem.SectionHeader
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Storefront
import com.aibot.serabutin.core.designsystem.IconLabel
import com.aibot.serabutin.core.designsystem.IconText
import com.aibot.serabutin.ui.theme.StatusProblem
import com.aibot.serabutin.ui.theme.StatusProgress
import com.aibot.serabutin.ui.theme.StatusReview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.core.designsystem.LevelBadge
import com.aibot.serabutin.di.AppContainer
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.domain.rules.LevelRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user
    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin
    val email: String = AppContainer.authRepository.currentEmail.orEmpty()

    init {
        AppContainer.authRepository.currentUid?.let { uid ->
            viewModelScope.launch {
                AppContainer.userRepository.observeUser(uid).collect { _user.value = it }
            }
            viewModelScope.launch { _isAdmin.value = AppContainer.adminRepository.isAdmin(uid) }
        }
    }

    fun logout() = AppContainer.authRepository.signOut()
}

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenAdmin: () -> Unit,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(),
) {
    val user by viewModel.user.collectAsState()
    val isAdmin by viewModel.isAdmin.collectAsState()
    UseBackdrop(BackdropStyle.Subtle)
    val side = Modifier.padding(horizontal = ScreenPadding)
    val divider = @Composable { Hairline(Modifier.padding(end = ScreenPadding), inset = ScreenPadding + 50.dp) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp)) { BackButton(onClick = onBack) }
        PageHeader("Profil")
        val u = user
        if (u == null) {
            CircularProgressIndicator(side.padding(vertical = 16.dp))
        } else {
            // ---------- identitas ----------
            Row(
                side.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Avatar(name = u.displayName, photoUrl = u.photoUrl, size = 64)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(u.displayName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(viewModel.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LevelBadge(LevelRules.displayLevel(u))
                }
            }

            // ---------- statistik: satu baris dengan pemisah vertikal ----------
            Row(
                side.fillMaxWidth().padding(top = 20.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color.White).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)).height(IntrinsicSize.Min).padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Stat("${u.tasksCompleted}", "Tugas selesai", Modifier.weight(1f))
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Stat(
                    if (u.ratingCount == 0L) "–" else "%.1f".format(u.ratingSum.toDouble() / u.ratingCount),
                    if (u.ratingCount == 0L) "Belum ada rating" else "Rating (${u.ratingCount})",
                    Modifier.weight(1f),
                )
            }

            // ---------- info ----------
            SectionHeader("Info", side.padding(top = 24.dp))
            InfoRow(Icons.Outlined.Place, "Kota", u.city.ifBlank { "–" })
            divider()
            InfoRow(Icons.Outlined.Handyman, "Keahlian", if (u.skills.isEmpty()) "–" else u.skills.joinToString())
            u.businessName?.let {
                divider()
                InfoRow(Icons.Outlined.Storefront, "Usaha", it)
            }

            // ---------- akun ----------
            SectionHeader("Akun", side.padding(top = 24.dp))
            ListRow(Icons.Outlined.Edit, "Ubah profil", onClick = onEditProfile)
            divider()
            ListRow(
                Icons.Outlined.VerifiedUser,
                if (u.level >= 2) "Status verifikasi" else "Verifikasi akun",
                onClick = onOpenVerification,
                subtitle = if (u.level >= 2) null else "Naik ke Level 2 untuk tugas tatap muka",
            )
            if (isAdmin) {
                divider()
                ListRow(Icons.Outlined.AdminPanelSettings, "Panel Admin", onClick = onOpenAdmin)
            }
        }
        Hairline(Modifier.padding(horizontal = ScreenPadding).padding(top = 8.dp))
        ListRow(
            Icons.AutoMirrored.Outlined.Logout,
            "Keluar",
            onClick = { viewModel.logout(); onLoggedOut() },
            titleColor = MaterialTheme.colorScheme.error,
            iconTint = MaterialTheme.colorScheme.error,
            showChevron = false,
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconWell(icon, size = 36.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
