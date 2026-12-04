package com.aibot.serabutin.feature.devtest

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aibot.serabutin.data.remote.CloudinaryUploader
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Layar uji sementara (Langkah 8 panduan). Hapus setelah semua tes hijau.
 * Uji 1: daftar akun, tulis users + wallets, baca config/app.
 * Uji 2: rules harus MENOLAK level = 2 saat daftar.
 * Uji 3: upload satu foto ke Cloudinary.
 */
@Composable
fun SmokeTestScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uploader = remember { CloudinaryUploader(context) }
    val scope = rememberCoroutineScope()
    var log by remember { mutableStateOf("Belum diuji") }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            log = "Mengunggah..."
            log = runCatching { "Cloudinary OK:\n" + uploader.upload(uri, "serabutin/test") }
                .getOrElse { "Cloudinary GAGAL: ${it.message}" }
        }
    }

    Column(modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Uji setup Serabut.in", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = { scope.launch { log = "Menguji..."; log = firebaseTest(level = 1) } },
            modifier = Modifier.fillMaxWidth()) { Text("1. Uji Firebase") }
        Button(onClick = { scope.launch { log = "Menguji..."; log = firebaseTest(level = 2) } },
            modifier = Modifier.fillMaxWidth()) { Text("2. Uji Rules (harus GAGAL)") }
        Button(onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()) { Text("3. Uji upload Cloudinary") }
        Text(log)
    }
}

private suspend fun firebaseTest(level: Int): String = runCatching {
    val auth = Firebase.auth
    val db = Firebase.firestore
    val email = "uji${System.currentTimeMillis()}@contoh.com"
    val user = auth.createUserWithEmailAndPassword(email, "rahasia123").await().user!!
    db.collection("users").document(user.uid)
        .set(mapOf("level" to level, "displayName" to "Akun Uji")).await()
    db.collection("wallets").document(user.uid)
        .set(mapOf("available" to 0L, "held" to 0L)).await()
    val radius = db.collection("config").document("app").get().await().getLong("checkInRadiusM")
    "Firebase OK\nuid = ${user.uid}\nradius = $radius m"
}.getOrElse { "Firebase GAGAL: ${it.message}" }
