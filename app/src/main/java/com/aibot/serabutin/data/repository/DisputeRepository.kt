package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.Dispute
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Hasil pembagian dana sengketa, dihitung sama persis untuk tampilan dan transaksi. */
data class SplitResult(val workerShare: Long, val fee: Long, val workerNet: Long, val posterBack: Long) {
    companion object {
        fun of(pay: Long, feePercent: Int, workerPct: Int): SplitResult {
            val workerShare = pay * workerPct / 100
            val fee = FeeCalculator.fee(workerShare, feePercent)
            return SplitResult(workerShare, fee, workerShare - fee, pay - workerShare)
        }
    }
}

/** disputes/{taskId}: satu sengketa per tugas. Dibuka pemberi tugas/penggarap, diputus Admin. */
class DisputeRepository(private val db: FirebaseFirestore) {
    private val disputes = db.collection("disputes")
    private val tasks = db.collection("tasks")
    private val wallets = db.collection("wallets")
    private val transactions = db.collection("transactions")

    /** Ajukan sengketa: tugas SUBMITTED/REVISION -> DISPUTED. Dana tetap ditahan. */
    suspend fun open(taskId: String, uid: String, name: String, reason: String) {
        val taskRef = tasks.document(taskId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val status = task.getString("status")
            check(status == TaskStatus.SUBMITTED.name || status == TaskStatus.REVISION.name) {
                "Sengketa hanya bisa diajukan saat hasil ditinjau atau direvisi"
            }
            t.set(
                disputes.document(taskId), mapOf(
                    "taskId" to taskId,
                    "taskTitle" to task.getString("title").orEmpty(),
                    "posterId" to task.getString("posterId"),
                    "workerId" to task.getString("workerId"),
                    "openedBy" to uid,
                    "openedByName" to name,
                    "reason" to reason,
                    "evidenceUrls" to emptyList<String>(),
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(taskRef, mapOf("status" to TaskStatus.DISPUTED.name, "updatedAt" to FieldValue.serverTimestamp()))
            null
        }.await()
    }

    fun observe(taskId: String): Flow<Dispute?> = callbackFlow {
        val reg = disputes.document(taskId).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.takeIf { it.exists() }?.toDispute())
        }
        awaitClose { reg.remove() }
    }

    /** Admin: sengketa yang belum diputus. */
    fun observeOpen(): Flow<List<Dispute>> = callbackFlow {
        val reg = disputes.whereEqualTo("resolved", false).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toDispute() }.sortedBy { it.createdAt })
        }
        awaitClose { reg.remove() }
    }

    /**
     * Admin memutus: [workerPct]% bayaran ke penggarap (dipotong biaya layanan),
     * sisanya kembali ke saldo tersedia pemberi tugas. Semua dalam satu transaksi.
     */
    suspend fun resolve(task: Task, workerPct: Int, note: String) {
        val workerId = checkNotNull(task.workerId) { "Tugas tidak punya penggarap" }
        val split = SplitResult.of(task.pay, task.feePercent, workerPct)
        val taskRef = tasks.document(task.id)
        db.runTransaction { t ->
            val fresh = t.get(taskRef)
            check(fresh.getString("status") == TaskStatus.DISPUTED.name) { "Tugas ini tidak sedang disengketakan" }

            t.update(taskRef, mapOf("status" to TaskStatus.RESOLVED.name, "updatedAt" to FieldValue.serverTimestamp()))
            t.update(
                disputes.document(task.id), mapOf(
                    "resolved" to true,
                    "workerPct" to workerPct,
                    "posterPct" to 100 - workerPct,
                    "decisionNote" to note,
                    "resolvedAt" to FieldValue.serverTimestamp(),
                )
            )
            // Pemberi tugas: dana ditahan dilepas, bagiannya kembali ke saldo tersedia
            val posterTx = transactions.document()
            t.update(
                wallets.document(task.posterId), buildMap<String, Any> {
                    put("held", FieldValue.increment(-task.pay))
                    put("available", FieldValue.increment(split.posterBack))
                    put("lastOp", "REFUND")
                    put("lastTaskId", task.id)
                    if (split.posterBack > 0) put("lastTxId", posterTx.id)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            )
            if (split.posterBack > 0) t.set(posterTx, tx(task.posterId, "REFUND", split.posterBack, task.id))

            if (split.workerNet > 0) {
                val workerTx = transactions.document()
                t.update(
                    wallets.document(workerId), mapOf(
                        "available" to FieldValue.increment(split.workerNet),
                        "lastOp" to "SPLIT", "lastTaskId" to task.id, "lastTxId" to workerTx.id,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                t.set(workerTx, tx(workerId, "SPLIT", split.workerNet, task.id))
            }
            if (split.fee > 0) {
                val feeTx = transactions.document()
                t.update(
                    wallets.document(TaskRepository.PLATFORM_WALLET), mapOf(
                        "available" to FieldValue.increment(split.fee),
                        "lastOp" to "FEE", "lastTaskId" to task.id, "lastTxId" to feeTx.id,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                t.set(feeTx, tx(TaskRepository.PLATFORM_WALLET, "FEE", split.fee, task.id))
            }
            null
        }.await()
    }

    private fun tx(uid: String, type: String, amount: Long, taskId: String) = mapOf(
        "uid" to uid, "type" to type, "amount" to amount, "taskId" to taskId,
        "createdAt" to FieldValue.serverTimestamp(),
    )

    private fun DocumentSnapshot.toDispute(): Dispute? = runCatching {
        @Suppress("UNCHECKED_CAST")
        Dispute(
            id = id,
            taskId = getString("taskId") ?: id,
            openedBy = getString("openedBy").orEmpty(),
            reason = getString("reason").orEmpty(),
            evidenceUrls = (get("evidenceUrls") as? List<String>).orEmpty(),
            resolved = getBoolean("resolved") ?: false,
            workerPct = getLong("workerPct")?.toInt(),
            posterPct = getLong("posterPct")?.toInt(),
            openedByName = getString("openedByName").orEmpty(),
            taskTitle = getString("taskTitle").orEmpty(),
            decisionNote = getString("decisionNote"),
            createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }.getOrNull()
}
