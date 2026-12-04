package com.aibot.serabutin.data.repository

import android.net.Uri
import android.util.Base64
import com.aibot.serabutin.data.remote.CloudinaryUploader
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.domain.model.Verification
import com.aibot.serabutin.domain.model.VerificationStatus
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Verifikasi L2. KTP dan selfie TIDAK diunggah ke Cloudinary (data pribadi):
 * dikecilkan (800 px, JPEG 60) lalu disimpan sebagai Base64 di
 * verifications/{uid}/images/{ktp|selfie}, yang hanya bisa dibaca Admin.
 */
class VerificationRepository(
    private val db: FirebaseFirestore,
    private val uploader: CloudinaryUploader,
) {
    private val verifications = db.collection("verifications")

    fun observeMine(uid: String): Flow<Verification?> = callbackFlow {
        val reg = verifications.document(uid).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.takeIf { it.exists() }?.toVerification())
        }
        awaitClose { reg.remove() }
    }

    /** Ajukan (atau ajukan ulang setelah ditolak). */
    suspend fun submit(user: User, ktp: Uri, selfie: Uri) {
        val (ktpB64, selfieB64) = withContext(Dispatchers.IO) {
            toBase64(ktp) to toBase64(selfie)
        }
        val ref = verifications.document(user.uid)
        // Foto dulu, baru status PENDING, supaya Admin tidak melihat pengajuan tanpa foto
        ref.collection("images").document("ktp").set(mapOf("data" to ktpB64)).await()
        ref.collection("images").document("selfie").set(mapOf("data" to selfieB64)).await()
        ref.set(
            mapOf(
                "status" to VerificationStatus.PENDING.name,
                "reason" to null,
                "displayName" to user.displayName,
                "city" to user.city,
                "submittedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private fun toBase64(uri: Uri): String =
        Base64.encodeToString(uploader.compress(uri, maxSide = 800, quality = 60), Base64.NO_WRAP)

    // ---------- Admin ----------

    fun observePending(): Flow<List<Verification>> = callbackFlow {
        val reg = verifications.whereEqualTo("status", VerificationStatus.PENDING.name)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                trySend(snap?.documents.orEmpty().mapNotNull { it.toVerification() }.sortedBy { it.submittedAt })
            }
        awaitClose { reg.remove() }
    }

    /** Base64 KTP dan selfie (hanya Admin yang boleh membaca). */
    suspend fun getImages(uid: String): Pair<String?, String?> {
        val images = verifications.document(uid).collection("images")
        val ktp = images.document("ktp").get().await().getString("data")
        val selfie = images.document("selfie").get().await().getString("data")
        return ktp to selfie
    }

    /** Setujui: status APPROVED dan level pengguna naik ke 2, dalam satu batch. */
    suspend fun approve(uid: String) {
        db.batch()
            .update(verifications.document(uid), mapOf("status" to VerificationStatus.APPROVED.name, "reason" to null, "decidedAt" to FieldValue.serverTimestamp()))
            .update(db.collection("users").document(uid), mapOf("level" to 2))
            .commit().await()
    }

    suspend fun reject(uid: String, reason: String) {
        verifications.document(uid)
            .update(mapOf("status" to VerificationStatus.REJECTED.name, "reason" to reason, "decidedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    private fun DocumentSnapshot.toVerification(): Verification? = runCatching {
        Verification(
            uid = id,
            status = VerificationStatus.valueOf(getString("status") ?: "PENDING"),
            reason = getString("reason"),
            displayName = getString("displayName").orEmpty(),
            city = getString("city").orEmpty(),
            submittedAt = getTimestamp("submittedAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }.getOrNull()
}
