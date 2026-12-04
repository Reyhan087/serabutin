package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.User
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Data profil yang diisi di layar Lengkapi Profil. */
data class ProfileInput(
    val displayName: String,
    val city: String,
    val skills: List<String>,
    val businessName: String?,
    val email: String,
    val phone: String,
    val emergencyName: String,
    val emergencyPhone: String,
)

class UserRepository(private val db: FirebaseFirestore) {

    suspend fun getUser(uid: String): User? =
        db.collection("users").document(uid).get().await().toUser()

    /** Profil yang ikut berubah otomatis (mis. level naik setelah verifikasi disetujui). */
    fun observeUser(uid: String): Flow<User?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.toUser())
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toUser(): User? {
        val doc = this
        val uid = doc.id
        if (!doc.exists()) return null
        @Suppress("UNCHECKED_CAST")
        val skills = (doc.get("skills") as? List<String>).orEmpty()
        return User(
            uid = uid,
            displayName = doc.getString("displayName").orEmpty(),
            photoUrl = doc.getString("photoUrl"),
            city = doc.getString("city").orEmpty(),
            skills = skills,
            businessName = doc.getString("businessName"),
            level = (doc.getLong("level") ?: 1L).toInt(),
            ratingSum = doc.getLong("ratingSum") ?: 0L,
            ratingCount = doc.getLong("ratingCount") ?: 0L,
            tasksCompleted = doc.getLong("tasksCompleted") ?: 0L,
            suspended = doc.getBoolean("suspended") ?: false,
        )
    }

    /** Penggarap dengan tugas selesai terbanyak (untuk "Penggarap teraktif" di Beranda). */
    suspend fun topWorkers(limit: Long = 5): List<User> =
        db.collection("users")
            .orderBy("tasksCompleted", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(limit)
            .get().await()
            .documents.mapNotNull { it.toUser() }
            .filter { it.tasksCompleted > 0 }

    /** Ubah profil publik. Hanya field ini yang boleh diubah sendiri (dicek Security Rules). */
    suspend fun updateProfile(uid: String, displayName: String, city: String, skills: List<String>, businessName: String?, photoUrl: String?) {
        db.collection("users").document(uid).update(
            mapOf(
                "displayName" to displayName,
                "city" to city,
                "skills" to skills,
                "businessName" to businessName,
                "photoUrl" to photoUrl,
            )
        ).await()
    }

    /**
     * Dipanggil sekali setelah daftar. Tiga dokumen ditulis sekaligus (batch):
     * users/{uid}, users/{uid}/private/profile, dan wallets/{uid} dengan saldo 0.
     */
    suspend fun createProfile(uid: String, input: ProfileInput) {
        val userRef = db.collection("users").document(uid)
        val batch = db.batch()
        batch.set(
            userRef, mapOf(
                "displayName" to input.displayName,
                "photoUrl" to null,
                "city" to input.city,
                "skills" to input.skills,
                "businessName" to input.businessName,
                "level" to 1,
                "ratingSum" to 0,
                "ratingCount" to 0,
                "tasksCompleted" to 0,
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            userRef.collection("private").document("profile"), mapOf(
                "email" to input.email,
                "phone" to input.phone,
                "emergencyContact" to mapOf("name" to input.emergencyName, "phone" to input.emergencyPhone),
            )
        )
        batch.set(db.collection("wallets").document(uid), mapOf("available" to 0L, "held" to 0L))
        batch.commit().await()
    }
}
