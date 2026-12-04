package com.aibot.serabutin.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
    val email: String = AppContainer.authRepository.currentEmail.orEmpty()

    init {
        viewModelScope.launch {
            val uid = AppContainer.authRepository.currentUid ?: return@launch
            _user.value = runCatching { AppContainer.userRepository.getUser(uid) }.getOrNull()
        }
    }

    fun logout() = AppContainer.authRepository.signOut()
}

@Composable
fun ProfileScreen(onLoggedOut: () -> Unit, modifier: Modifier = Modifier, viewModel: ProfileViewModel = viewModel()) {
    val user by viewModel.user.collectAsState()
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        val u = user
        if (u == null) {
            CircularProgressIndicator()
        } else {
            Text(u.displayName, style = MaterialTheme.typography.titleLarge)
            LevelBadge(LevelRules.displayLevel(u))
            Text(viewModel.email)
            Text("Kota: ${u.city}")
            if (u.skills.isNotEmpty()) Text("Keahlian: ${u.skills.joinToString()}")
            u.businessName?.let { Text("Usaha: $it") }
            Text("Tugas selesai: ${u.tasksCompleted}")
        }
        OutlinedButton(
            onClick = { viewModel.logout(); onLoggedOut() },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) { Text("Keluar") }
    }
}
