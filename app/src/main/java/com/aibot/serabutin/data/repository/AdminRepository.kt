package com.aibot.serabutin.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Akun Admin = akun yang punya dokumen admins/{uid} (dibuat manual di Firebase Console).
 * Pengguna biasa tidak bisa membuat dokumen ini karena Security Rules menolak semua penulisan.
 */
class AdminRepository(private val db: FirebaseFirestore) {
    suspend fun isAdmin(uid: String): Boolean =
        runCatching { db.collection("admins").document(uid).get().await().exists() }.getOrDefault(false)
}
