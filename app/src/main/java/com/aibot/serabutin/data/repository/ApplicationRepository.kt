package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.ApplicationStatus
import com.aibot.serabutin.domain.model.TaskApplication
import com.aibot.serabutin.domain.model.User
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Lamaran: tasks/{taskId}/applications/{workerId}. Satu orang hanya bisa satu lamaran per tugas. */
class ApplicationRepository(private val db: FirebaseFirestore) {
    private fun ref(taskId: String, workerId: String) =
        db.collection("tasks").document(taskId).collection("applications").document(workerId)

    /** Kirim lamaran. Rules menolak kalau tugas milik sendiri, tidak Terbuka, atau level kurang. */
    suspend fun apply(taskId: String, worker: User, note: String) {
        val rating = if (worker.ratingCount == 0L) 0.0 else worker.ratingSum.toDouble() / worker.ratingCount
        ref(taskId, worker.uid).set(
            mapOf(
                "workerId" to worker.uid,
                "workerName" to worker.displayName,
                "workerLevel" to worker.level,
                "workerRating" to rating,
                "workerTasksCompleted" to worker.tasksCompleted,
                "note" to note,
                "status" to ApplicationStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /** Lamaran saya di tugas ini (null kalau belum melamar). */
    fun observeMine(taskId: String, uid: String): Flow<TaskApplication?> = callbackFlow {
        val reg = ref(taskId, uid).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.takeIf { it.exists() }?.toApplication(taskId))
        }
        awaitClose { reg.remove() }
    }

    /** Semua pelamar sebuah tugas (hanya pemilik tugas yang boleh membaca). */
    fun observeForTask(taskId: String): Flow<List<TaskApplication>> = callbackFlow {
        val reg = db.collection("tasks").document(taskId).collection("applications")
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                trySend(snap?.documents.orEmpty().mapNotNull { it.toApplication(taskId) })
            }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toApplication(taskId: String): TaskApplication? = runCatching {
        TaskApplication(
            taskId = taskId,
            workerId = id,
            workerName = getString("workerName").orEmpty(),
            workerLevel = (getLong("workerLevel") ?: 1L).toInt(),
            workerRating = getDouble("workerRating") ?: 0.0,
            note = getString("note").orEmpty(),
            status = ApplicationStatus.valueOf(getString("status") ?: "PENDING"),
            workerTasksCompleted = getLong("workerTasksCompleted") ?: 0L,
        )
    }.getOrNull()
}
