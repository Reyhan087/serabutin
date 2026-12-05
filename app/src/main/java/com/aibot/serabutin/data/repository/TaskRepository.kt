package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.GeoPoint
import com.aibot.serabutin.domain.model.Proof
import com.aibot.serabutin.domain.model.Task
import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.aibot.serabutin.domain.rules.FeeCalculator
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import com.google.firebase.firestore.GeoPoint as FirestoreGeoPoint

/** Isi formulir Pasang Tugas sebelum disimpan. */
data class NewTask(
    val title: String,
    val description: String,
    val category: String,
    val type: TaskType,
    val pay: Long,
    val startAt: Long,          // epoch millis
    val durationMin: Int,
    val location: GeoPoint?,    // wajib untuk ONSITE
    val address: String?,
    val serviceId: String? = null,       // dari "Pesan jasa"
    val serviceOwnerId: String? = null,
    val photoUrls: List<String> = emptyList(),
)

/** Saldo tidak cukup untuk menerbitkan tugas. [shortBy] = kekurangannya. */
class InsufficientBalanceException(val shortBy: Long) : Exception("Saldo kurang")

class TaskRepository(private val db: FirebaseFirestore) {
    companion object {
        /** Dompet penampung biaya layanan (dibuat manual di Console, Langkah 7a). */
        const val PLATFORM_WALLET = "platform"
    }

    private val tasks = db.collection("tasks")
    private val wallets = db.collection("wallets")
    private val transactions = db.collection("transactions")
    private val configRef = db.collection("config").document("app")

    /** Simpan tugas sebagai DRAFT. Mengembalikan id tugas. */
    suspend fun createDraft(input: NewTask, poster: User): String {
        val ref = tasks.document()
        val data = mutableMapOf<String, Any?>(
            "posterId" to poster.uid,
            "posterName" to poster.displayName,
            "posterLevel" to poster.level,
            "title" to input.title,
            "description" to input.description,
            "category" to input.category,
            "type" to input.type.name,
            "pay" to input.pay,
            "feePercent" to 0,
            "feeAmount" to 0L,
            "startAt" to Timestamp(Date(input.startAt)),
            "durationMin" to input.durationMin,
            "location" to input.location?.let { FirestoreGeoPoint(it.lat, it.lng) },
            "address" to input.address,
            "status" to TaskStatus.DRAFT.name,
            "workerId" to null,
            "revisionCount" to 0,
            "submittedAt" to null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (input.photoUrls.isNotEmpty()) data["photoUrls"] = input.photoUrls
        if (input.serviceId != null) {
            data["serviceId"] = input.serviceId
            data["serviceOwnerId"] = input.serviceOwnerId
        }
        ref.set(data).await()
        return ref.id
    }

    /**
     * Terbitkan: DRAFT -> OPEN, bayaran pindah dari saldo tersedia ke dana ditahan,
     * dicatat sebagai transaksi HOLD. Semua dalam satu transaksi Firestore.
     */
    suspend fun publish(taskId: String, uid: String) {
        val taskRef = tasks.document(taskId)
        val walletRef = wallets.document(uid)
        val txRef = transactions.document()
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val wallet = t.get(walletRef)
            val config = t.get(configRef)
            check(task.getString("status") == TaskStatus.DRAFT.name) { "Tugas ini sudah diterbitkan" }
            val pay = task.getLong("pay") ?: 0L
            val available = wallet.getLong("available") ?: 0L
            val held = wallet.getLong("held") ?: 0L
            if (available < pay) throw InsufficientBalanceException(pay - available)
            val feePercent = (config.getLong("serviceFeePercent") ?: 5L).toInt()

            t.update(
                taskRef, mapOf(
                    "status" to TaskStatus.OPEN.name,
                    "feePercent" to feePercent,
                    "feeAmount" to FeeCalculator.fee(pay, feePercent),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(
                walletRef, mapOf(
                    "available" to available - pay,
                    "held" to held + pay,
                    "lastOp" to "HOLD",
                    "lastTaskId" to taskId,
                    "lastTxId" to txRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.set(txRef, txData(uid, "HOLD", pay, taskId))
            null
        }.await()
    }

    /** Batalkan tugas OPEN (belum ada penggarap): dana ditahan kembali ke saldo tersedia. */
    suspend fun cancel(taskId: String, uid: String) {
        val taskRef = tasks.document(taskId)
        val walletRef = wallets.document(uid)
        val txRef = transactions.document()
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val wallet = t.get(walletRef)
            check(task.getString("status") == TaskStatus.OPEN.name) { "Hanya tugas Terbuka yang bisa dibatalkan" }
            val pay = task.getLong("pay") ?: 0L
            val available = wallet.getLong("available") ?: 0L
            val held = wallet.getLong("held") ?: 0L

            t.update(taskRef, mapOf("status" to TaskStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp()))
            t.update(
                walletRef, mapOf(
                    "available" to available + pay,
                    "held" to held - pay,
                    "lastOp" to "REFUND",
                    "lastTaskId" to taskId,
                    "lastTxId" to txRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.set(txRef, txData(uid, "REFUND", pay, taskId))
            null
        }.await()
    }

    /** Hapus tugas yang masih DRAFT. */
    suspend fun deleteDraft(taskId: String) {
        tasks.document(taskId).delete().await()
    }

    /** Tugas yang dipasang [uid], terbaru di atas (diurutkan di HP, tanpa indeks komposit). */
    fun observePostedBy(uid: String): Flow<List<Task>> = callbackFlow {
        val reg = tasks.whereEqualTo("posterId", uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            val list = snap?.documents.orEmpty()
                .mapNotNull { it.toTaskOrNull() }
                .sortedByDescending { it.createdAt }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /**
     * Tugas Terbuka terbaru untuk Beranda. Tanpa orderBy supaya tidak butuh indeks komposit;
     * diurutkan dan dibatasi 50 di HP.
     */
    fun observeOpenTasks(): Flow<List<Task>> = callbackFlow {
        val reg = tasks.whereEqualTo("status", TaskStatus.OPEN.name).limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toTaskOrNull() }
                    .sortedByDescending { it.createdAt }
                    .take(50)
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Satu tugas, ikut berubah otomatis. null kalau tidak ada atau tidak boleh dibaca. */
    fun observeTask(taskId: String): Flow<Task?> = callbackFlow {
        val reg = tasks.document(taskId).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.takeIf { it.exists() }?.toTaskOrNull())
        }
        awaitClose { reg.remove() }
    }

    /** Tugas yang sedang/pernah dikerjakan [uid] sebagai penggarap. */
    /** Pesanan masuk: tugas yang dibuat orang lain dari jasa milik [uid]. */
    fun observeServiceOrdersFor(uid: String): Flow<List<Task>> = callbackFlow {
        val reg = tasks.whereEqualTo("serviceOwnerId", uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(
                snap?.documents.orEmpty().mapNotNull { it.toTaskOrNull() }
                    .filter { it.status != TaskStatus.DRAFT }
                    .sortedByDescending { it.createdAt }
            )
        }
        awaitClose { reg.remove() }
    }

    fun observeWorkingOn(uid: String): Flow<List<Task>> = callbackFlow {
        val reg = tasks.whereEqualTo("workerId", uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toTaskOrNull() }.sortedByDescending { it.startAt })
        }
        awaitClose { reg.remove() }
    }

    /**
     * Pilih penggarap: OPEN -> IN_PROGRESS, workerId diisi, lamarannya jadi ACCEPTED.
     * Dana tetap ditahan sampai hasil disetujui.
     */
    suspend fun chooseWorker(taskId: String, workerId: String) {
        val taskRef = tasks.document(taskId)
        val appRef = taskRef.collection("applications").document(workerId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val app = t.get(appRef)
            check(task.getString("status") == TaskStatus.OPEN.name) { "Tugas ini sudah tidak Terbuka" }
            check(app.exists()) { "Lamaran tidak ditemukan" }
            t.update(
                taskRef, mapOf(
                    "status" to TaskStatus.IN_PROGRESS.name,
                    "workerId" to workerId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(appRef, mapOf("status" to "ACCEPTED"))
            null
        }.await()
    }

    // ---------- pengerjaan, bukti, tinjau, pencairan ----------

    /**
     * Penggarap mengirim hasil kerja: bukti ronde ke-N disimpan di tasks/{id}/proofs/round-N,
     * tugas IN_PROGRESS/REVISION -> SUBMITTED, submittedAt = waktu server (untuk hitungan 72 jam).
     */
    suspend fun submitProof(taskId: String, uid: String, photoUrls: List<String>, note: String) {
        val taskRef = tasks.document(taskId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val status = task.getString("status")
            check(status == TaskStatus.IN_PROGRESS.name || status == TaskStatus.REVISION.name) { "Tugas ini tidak sedang dikerjakan" }
            check(task.getString("workerId") == uid) { "Kamu bukan penggarap tugas ini" }
            val round = (task.getLong("revisionCount") ?: 0L) + 1
            t.set(
                taskRef.collection("proofs").document("round-$round"), mapOf(
                    "round" to round,
                    "photoUrls" to photoUrls,
                    "note" to note,
                    "workerId" to uid,
                    "submittedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(
                taskRef, mapOf(
                    "status" to TaskStatus.SUBMITTED.name,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (task.getString("type") == TaskType.ONSITE.name) {
                // Mode Aman selesai: catat PROOF_SENT dan hapus lokasi terakhir (privasi)
                t.update(
                    db.collection("safeSessions").document(taskId), mapOf(
                        "events" to FieldValue.arrayUnion(mapOf("type" to "PROOF_SENT", "at" to Timestamp.now())),
                        "lastLocation" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            null
        }.await()
    }

    /** Semua bukti sebuah tugas, ronde terbaru di atas. */
    fun observeProofs(taskId: String): Flow<List<Proof>> = callbackFlow {
        val reg = tasks.document(taskId).collection("proofs").addSnapshotListener { snap, err ->
            if (err != null) { trySend(emptyList()); return@addSnapshotListener }
            @Suppress("UNCHECKED_CAST")
            val list = snap?.documents.orEmpty().map { d ->
                Proof(
                    round = (d.getLong("round") ?: 1L).toInt(),
                    photoUrls = (d.get("photoUrls") as? List<String>).orEmpty(),
                    note = d.getString("note").orEmpty(),
                    submittedAt = d.getTimestamp("submittedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                )
            }.sortedByDescending { it.round }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /** Pemberi tugas minta revisi: SUBMITTED -> REVISION, revisionCount + 1 (maks. dari config). */
    suspend fun requestRevision(taskId: String, note: String) {
        val taskRef = tasks.document(taskId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            val config = t.get(configRef)
            check(task.getString("status") == TaskStatus.SUBMITTED.name) { "Hasil belum dikirim" }
            val count = task.getLong("revisionCount") ?: 0L
            val max = config.getLong("maxRevisions") ?: 2L
            check(count < max) { "Batas revisi ($max kali) sudah habis. Setujui atau ajukan sengketa." }
            t.update(
                taskRef, mapOf(
                    "status" to TaskStatus.REVISION.name,
                    "revisionCount" to count + 1,
                    "revisionNote" to note,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            null
        }.await()
    }

    /**
     * Dana cair (SUBMITTED -> COMPLETED). Dipanggil pemberi tugas (Setujui) atau penggarap
     * (Klaim Pembayaran setelah 72 jam). Dalam satu transaksi:
     * dompet pemberi tugas held - pay, dompet penggarap available + (pay - fee),
     * dompet platform available + fee, transaksi RELEASE + FEE, tasksCompleted penggarap + 1.
     */
    suspend fun release(taskId: String) {
        val taskRef = tasks.document(taskId)
        db.runTransaction { t ->
            val task = t.get(taskRef)
            check(task.getString("status") == TaskStatus.SUBMITTED.name) { "Tugas ini belum menunggu persetujuan" }
            val pay = task.getLong("pay") ?: 0L
            val fee = task.getLong("feeAmount") ?: 0L
            val posterId = task.getString("posterId")!!
            val workerId = task.getString("workerId")!!
            val releaseTx = transactions.document()
            val feeTx = transactions.document()

            t.update(taskRef, mapOf("status" to TaskStatus.COMPLETED.name, "updatedAt" to FieldValue.serverTimestamp()))
            t.update(
                wallets.document(posterId), mapOf(
                    "held" to FieldValue.increment(-pay),
                    "lastOp" to "RELEASE",
                    "lastTaskId" to taskId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.update(
                wallets.document(workerId), mapOf(
                    "available" to FieldValue.increment(pay - fee),
                    "lastOp" to "RELEASE",
                    "lastTaskId" to taskId,
                    "lastTxId" to releaseTx.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.set(releaseTx, txData(workerId, "RELEASE", pay - fee, taskId))
            if (fee > 0) {
                t.update(
                    wallets.document(PLATFORM_WALLET), mapOf(
                        "available" to FieldValue.increment(fee),
                        "lastOp" to "FEE",
                        "lastTaskId" to taskId,
                        "lastTxId" to feeTx.id,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                t.set(feeTx, txData(PLATFORM_WALLET, "FEE", fee, taskId))
            }
            t.update(
                db.collection("users").document(workerId), mapOf(
                    "tasksCompleted" to FieldValue.increment(1),
                    "lastCompletedTaskId" to taskId,
                )
            )
            null
        }.await()
    }

    private fun txData(uid: String, type: String, amount: Long, taskId: String?) = mapOf(
        "uid" to uid,
        "type" to type,
        "amount" to amount,
        "taskId" to taskId,
        "createdAt" to FieldValue.serverTimestamp(),
    )
}

/** Ubah dokumen Firestore menjadi model Task. Dokumen rusak dilewati (null). */
fun DocumentSnapshot.toTaskOrNull(): Task? = runCatching {
    val geo = getGeoPoint("location")
    Task(
        id = id,
        posterId = getString("posterId")!!,
        posterName = getString("posterName").orEmpty(),
        posterLevel = (getLong("posterLevel") ?: 1L).toInt(),
        title = getString("title").orEmpty(),
        description = getString("description").orEmpty(),
        category = getString("category").orEmpty(),
        type = TaskType.valueOf(getString("type") ?: "ONLINE"),
        pay = getLong("pay") ?: 0L,
        feePercent = (getLong("feePercent") ?: 0L).toInt(),
        feeAmount = getLong("feeAmount") ?: 0L,
        startAt = getTimestamp("startAt")?.toDate()?.time ?: 0L,
        durationMin = (getLong("durationMin") ?: 0L).toInt(),
        location = geo?.let { GeoPoint(it.latitude, it.longitude) },
        address = getString("address"),
        status = TaskStatus.valueOf(getString("status") ?: "DRAFT"),
        workerId = getString("workerId"),
        revisionCount = (getLong("revisionCount") ?: 0L).toInt(),
        revisionNote = getString("revisionNote"),
        submittedAt = getTimestamp("submittedAt")?.toDate()?.time,
        createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        serviceId = getString("serviceId"),
        serviceOwnerId = getString("serviceOwnerId"),
        photoUrls = (get("photoUrls") as? List<*>).orEmpty().filterIsInstance<String>(),
    )
}.getOrNull()
