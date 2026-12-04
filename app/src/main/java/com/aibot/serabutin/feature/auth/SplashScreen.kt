package com.aibot.serabutin.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.core.designsystem.BrandLogo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class StartDestination { LOGIN, COMPLETE_PROFILE, MAIN }

/** S-01 Splash: cek sesi login, lalu arahkan ke layar yang sesuai. */
class SplashViewModel : ViewModel() {
    private val _destination = MutableStateFlow<StartDestination?>(null)
    val destination: StateFlow<StartDestination?> = _destination

    init {
        viewModelScope.launch {
            val uid = AppContainer.authRepository.currentUid
            _destination.value = when {
                uid == null -> StartDestination.LOGIN
                runCatching { AppContainer.userRepository.getUser(uid) }.getOrNull() == null ->
                    StartDestination.COMPLETE_PROFILE
                else -> StartDestination.MAIN
            }
        }
    }
}

@Composable
fun SplashScreen(onDecided: (StartDestination) -> Unit, viewModel: SplashViewModel = viewModel()) {
    val destination by viewModel.destination.collectAsState()
    LaunchedEffect(destination) { destination?.let(onDecided) }

    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogo()
        Text("Serabutan, tapi tertata.", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        CircularProgressIndicator()
    }
}
