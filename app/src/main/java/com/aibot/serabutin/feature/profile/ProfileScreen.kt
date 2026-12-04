package com.aibot.serabutin.feature.profile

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
    onLoggedOut: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenAdmin: () -> Unit,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(),
) {
    val user by viewModel.user.collectAsState()
    val isAdmin by viewModel.isAdmin.collectAsState()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        val u = user
        if (u == null) {
            CircularProgressIndicator()
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Avatar(name = u.displayName, photoUrl = u.photoUrl, size = 72)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(u.displayName, style = MaterialTheme.typography.titleLarge)
                    LevelBadge(LevelRules.displayLevel(u))
                    Text(viewModel.email, style = MaterialTheme.typography.bodySmall)
                }
            }
            Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Stat("${u.tasksCompleted}", "Tugas selesai")
                    Stat(
                        if (u.ratingCount == 0L) "-" else "%.1f / 5".format(u.ratingSum.toDouble() / u.ratingCount),
                        if (u.ratingCount == 0L) "Belum ada rating" else "${u.ratingCount} ulasan",
                    )
                }
            }
            IconText(Icons.Outlined.Place, u.city, iconTint = StatusProblem)
            if (u.skills.isNotEmpty()) IconText(Icons.Outlined.Handyman, u.skills.joinToString(), iconTint = StatusReview, maxLines = 3)
            u.businessName?.let { IconText(Icons.Outlined.Storefront, it, iconTint = StatusProgress) }
            OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Ubah profil") }
            OutlinedButton(onClick = onOpenVerification, modifier = Modifier.fillMaxWidth()) {
                Text(if (u.level >= 2) "Status verifikasi" else "Verifikasi akun (naik ke Level 2)")
            }
        }
        if (isAdmin) {
            Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) { IconLabel(Icons.Outlined.AdminPanelSettings, "Panel Admin") }
        }
        OutlinedButton(
            onClick = { viewModel.logout(); onLoggedOut() },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) { Text("Keluar") }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
