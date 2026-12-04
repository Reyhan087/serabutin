package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.TaskStatus
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class Review(val taskId: String, val stars: Int, val comment: String, val posterName: String, val createdAt: Long)

/** S-13 Rating: reviews/{taskId}, satu ulasan dari pemberi tugas untuk penggarap per tugas. */
class ReviewRepository(private val db: FirebaseFirestore) {
    private val reviews = db.collection("reviews")

    fun observe(taskId: String): Flow<Review?> = callbackFlow {
        val reg = reviews.document(taskId).addSnapshotListener { snap, err ->
            if (err != null || snap == null || !snap.exists()) { trySend(null); return@addSnapshotListener }
            trySend(
                Review(
                    taskId = taskId,
                    stars = (snap.getLong("stars") ?: 0L).toInt(),
                    comment = snap.getString("comment").orEmpty(),
                    posterName = snap.getString("posterName").orEmpty(),
                    createdAt = snap.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                )
            )
        }
        awaitClose { reg.remove() }
    }

    /** Simpan ulasan dan tambahkan ke ratingSum/ratingCount penggarap dalam satu transaksi. */
    suspend fun rate(taskId: String, stars: Int, comment: String) {
        require(stars in 1..5)
        val taskRef = db.collection("tasks").document(taskId)
        val reviewRef = reviews.document(taskId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            check(task.getString("status") == TaskStatus.COMPLETED.name) { "Rating hanya untuk tugas yang selesai" }
            check(!t.get(reviewRef).exists()) { "Tugas ini sudah diberi rating" }
            val workerId = task.getString("workerId")!!
            t.set(
                reviewRef, mapOf(
                    "taskId" to taskId,
                    "posterId" to task.getString("posterId"),
                    "posterName" to task.getString("posterName"),
                    "workerId" to workerId,
                    "stars" to stars,
                    "comment" to comment,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(
                db.collection("users").document(workerId), mapOf(
                    "ratingSum" to FieldValue.increment(stars.toLong()),
                    "ratingCount" to FieldValue.increment(1),
                    "lastReviewTaskId" to taskId,
                )
            )
            null
        }.await()
    }
}
