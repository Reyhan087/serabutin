package com.aibot.serabutin.feature.profile

import android.net.Uri
import com.aibot.serabutin.core.designsystem.BackButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aibot.serabutin.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditProfileUiState(
    val loaded: Boolean = false,
    val displayName: String = "",
    val city: String = "",
    val skills: String = "",           // dipisah koma
    val businessName: String = "",
    val photoUrl: String? = null,
    val newPhoto: Uri? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

class EditProfileViewModel : ViewModel() {
    private val uid = AppContainer.authRepository.currentUid
    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state

    init {
        viewModelScope.launch {
            val u = uid?.let { runCatching { AppContainer.userRepository.getUser(it) }.getOrNull() }
            _state.update {
                it.copy(
                    loaded = true,
                    displayName = u?.displayName.orEmpty(),
                    city = u?.city.orEmpty(),
                    skills = u?.skills.orEmpty().joinToString(", "),
                    businessName = u?.businessName.orEmpty(),
                    photoUrl = u?.photoUrl,
                )
            }
        }
    }

    fun onName(v: String) = _state.update { it.copy(displayName = v.take(50), error = null) }
    fun onCity(v: String) = _state.update { it.copy(city = v.take(40), error = null) }
    fun onSkills(v: String) = _state.update { it.copy(skills = v.take(200), error = null) }
    fun onBusiness(v: String) = _state.update { it.copy(businessName = v.take(60), error = null) }
    fun onPhoto(uri: Uri?) { if (uri != null) _state.update { it.copy(newPhoto = uri, error = null) } }

    fun save() {
        val s = _state.value
        val u = uid ?: return
        if (s.displayName.trim().length < 3) { _state.update { it.copy(error = "Nama minimal 3 huruf") }; return }
        if (s.city.isBlank()) { _state.update { it.copy(error = "Isi kota") }; return }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val photo = s.newPhoto?.let { AppContainer.cloudinaryUploader.upload(it, "serabutin/avatars") } ?: s.photoUrl
                AppContainer.userRepository.updateProfile(
                    uid = u,
                    displayName = s.displayName.trim(),
                    city = s.city.trim(),
                    skills = s.skills.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    businessName = s.businessName.trim().ifEmpty { null },
                    photoUrl = photo,
                )
            }.onSuccess { _state.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e -> _state.update { it.copy(isSaving = false, error = "Gagal menyimpan: ${e.message}") } }
        }
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit, viewModel: EditProfileViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { viewModel.onPhoto(it) }

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackButton(onClick = onBack)
        Text("Ubah Profil", style = MaterialTheme.typography.headlineSmall)
        if (!state.loaded) {
            CircularProgressIndicator()
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Avatar(name = state.displayName, photoUrl = state.photoUrl, localPhoto = state.newPhoto, size = 80)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !state.isSaving,
                ) { Text("Ganti foto profil") }
            }
            OutlinedTextField(state.displayName, viewModel::onName, label = { Text("Nama tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state.city, viewModel::onCity, label = { Text("Kota") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                state.skills, viewModel::onSkills,
                label = { Text("Keahlian (pisahkan dengan koma)") },
                placeholder = { Text("Contoh: Desain, Ketik, Antar barang") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(state.businessName, viewModel::onBusiness, label = { Text("Nama usaha (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Nomor HP dan kontak darurat disimpan terpisah dan tidak tampil ke pengguna lain.", style = MaterialTheme.typography.bodySmall)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = viewModel::save, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isSaving) "Menyimpan..." else "Simpan")
            }
        }
    }
}
