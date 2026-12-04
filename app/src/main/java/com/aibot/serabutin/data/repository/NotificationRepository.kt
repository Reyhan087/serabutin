package com.aibot.serabutin.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val taskId: String?,
    val read: Boolean,
    val createdAt: Long,
)

/**
 * Notifikasi dalam aplikasi: notifications/{uid}/items/{id}.
 * Ditulis oleh pengguna yang melakukan aksi (mis. pelamar menulis ke pemberi tugas).
 * Tanpa push notification (FCM butuh server), jadi muncul saat aplikasi dibuka.
 */
class NotificationRepository(private val db: FirebaseFirestore) {
    private fun items(uid: String) = db.collection("notifications").document(uid).collection("items")

    /** Kirim notifikasi. Gagal kirim tidak boleh menggagalkan aksi utama, jadi error diabaikan. */
    suspend fun send(toUid: String?, fromUid: String?, title: String, body: String, taskId: String? = null) {
        if (toUid.isNullOrBlank() || fromUid.isNullOrBlank() || toUid == fromUid) return
        runCatching {
            items(toUid).add(
                mapOf(
                    "title" to title,
                    "body" to body,
                    "taskId" to taskId,
                    "fromUid" to fromUid,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    fun observe(uid: String): Flow<List<AppNotification>> = callbackFlow {
        val reg = items(uid).addSnapshotListener { snap, err ->
            if (err != null) { trySend(emptyList()); return@addSnapshotListener }
            trySend(
                snap?.documents.orEmpty().map { d ->
                    AppNotification(
                        id = d.id,
                        title = d.getString("title").orEmpty(),
                        body = d.getString("body").orEmpty(),
                        taskId = d.getString("taskId"),
                        read = d.getBoolean("read") ?: false,
                        createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }.sortedByDescending { it.createdAt }.take(100)
            )
        }
        awaitClose { reg.remove() }
    }

    suspend fun markRead(uid: String, id: String) {
        runCatching { items(uid).document(id).update("read", true).await() }
    }

    suspend fun markAllRead(uid: String, unreadIds: List<String>) {
        if (unreadIds.isEmpty()) return
        runCatching {
            val batch = db.batch()
            unreadIds.take(400).forEach { batch.update(items(uid).document(it), "read", true) }
            batch.commit().await()
        }
    }
}
