package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.Transaction
import com.aibot.serabutin.domain.model.TxType
import com.aibot.serabutin.domain.model.Wallet
import com.aibot.serabutin.domain.model.Withdrawal
import com.aibot.serabutin.domain.model.WithdrawalStatus
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Dompet dan riwayat transaksi.
 * Saldo hanya boleh berubah lewat fungsi di sini, dan setiap perubahan
 * selalu ditulis bersama dokumen transactions dalam satu batch (dicek Security Rules).
 */
class WalletRepository(private val db: FirebaseFirestore) {

    /** Saldo dompet, ikut berubah otomatis kalau dokumen di Firestore berubah. */
    fun observeWallet(uid: String): Flow<Wallet> = callbackFlow {
        val reg = db.collection("wallets").document(uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(
                Wallet(
                    available = snap?.getLong("available") ?: 0L,
                    held = snap?.getLong("held") ?: 0L,
                )
            )
        }
        awaitClose { reg.remove() }
    }

    /**
     * Riwayat transaksi milik [uid], terbaru di atas.
     * Diurutkan di HP supaya tidak perlu membuat indeks komposit dulu.
     */
    fun observeTransactions(uid: String): Flow<List<Transaction>> = callbackFlow {
        val reg = db.collection("transactions").whereEqualTo("uid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents.orEmpty().mapNotNull { d ->
                    val type = runCatching { TxType.valueOf(d.getString("type").orEmpty()) }.getOrNull()
                        ?: return@mapNotNull null
                    Transaction(
                        id = d.id,
                        uid = uid,
                        type = type,
                        amount = d.getLong("amount") ?: 0L,
                        taskId = d.getString("taskId"),
                        // createdAt masih null sesaat sebelum server mengisi waktunya
                        createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Top-up simulasi: saldo tersedia bertambah [amount], tercatat sebagai TOPUP. */
    suspend fun topUp(uid: String, amount: Long) {
        require(amount in 1..MAX_TOPUP) { "Nominal top-up 1 sampai ${MAX_TOPUP}" }
        val txRef = db.collection("transactions").document()
        val walletRef = db.collection("wallets").document(uid)
        db.batch()
            .update(
                walletRef,
                mapOf(
                    "available" to FieldValue.increment(amount),
                    "lastOp" to "TOPUP",
                    "lastTxId" to txRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .set(
                txRef,
                mapOf(
                    "uid" to uid,
                    "type" to "TOPUP",
                    "amount" to amount,
                    "taskId" to null,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            .commit().await()
    }

    // ---------- Tarik saldo (S-15) dan antrian penarikan Admin (S-24) ----------

    /**
     * Ajukan penarikan: saldo tersedia langsung berkurang, tercatat WITHDRAW, dan
     * withdrawals/{id} berstatus REQUESTED sampai Admin menandai selesai (transfer manual).
     * id penarikan sama dengan id transaksinya supaya rules bisa mencocokkan.
     */
    suspend fun requestWithdraw(uid: String, name: String, amount: Long, method: String, accountNumber: String, accountName: String) {
        val txRef = db.collection("transactions").document()
        val wRef = db.collection("withdrawals").document(txRef.id)
        db.runTransaction { t ->
            val wallet = t.get(db.collection("wallets").document(uid))
            val available = wallet.getLong("available") ?: 0L
            check(available >= amount) { "Saldo tersedia tidak cukup" }
            t.update(
                db.collection("wallets").document(uid), mapOf(
                    "available" to available - amount,
                    "lastOp" to "WITHDRAW",
                    "lastTxId" to txRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            t.set(txRef, mapOf("uid" to uid, "type" to "WITHDRAW", "amount" to amount, "taskId" to null, "createdAt" to FieldValue.serverTimestamp()))
            t.set(
                wRef, mapOf(
                    "uid" to uid, "name" to name, "amount" to amount,
                    "method" to method, "accountNumber" to accountNumber, "accountName" to accountName,
                    "status" to WithdrawalStatus.REQUESTED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            null
        }.await()
    }

    fun observeMyWithdrawals(uid: String): Flow<List<Withdrawal>> =
        observeWithdrawals(db.collection("withdrawals").whereEqualTo("uid", uid))

    /** Admin: penarikan yang belum diproses. */
    fun observePendingWithdrawals(): Flow<List<Withdrawal>> =
        observeWithdrawals(db.collection("withdrawals").whereEqualTo("status", WithdrawalStatus.REQUESTED.name))

    private fun observeWithdrawals(q: Query): Flow<List<Withdrawal>> = callbackFlow {
        val reg = q.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            val list = snap?.documents.orEmpty().mapNotNull { d ->
                runCatching {
                    Withdrawal(
                        id = d.id,
                        uid = d.getString("uid").orEmpty(),
                        name = d.getString("name").orEmpty(),
                        amount = d.getLong("amount") ?: 0L,
                        method = d.getString("method").orEmpty(),
                        accountNumber = d.getString("accountNumber").orEmpty(),
                        accountName = d.getString("accountName").orEmpty(),
                        status = WithdrawalStatus.valueOf(d.getString("status") ?: "REQUESTED"),
                        createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }.getOrNull()
            }.sortedByDescending { it.createdAt }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    /** Admin sudah mentransfer manual. */
    suspend fun markWithdrawDone(id: String) {
        db.collection("withdrawals").document(id)
            .update(mapOf("status" to WithdrawalStatus.DONE.name, "processedAt" to FieldValue.serverTimestamp())).await()
    }

    /** Admin menolak: status REJECTED dan saldo dikembalikan (REFUND). */
    suspend fun rejectWithdraw(w: Withdrawal) {
        val txRef = db.collection("transactions").document()
        db.batch()
            .update(db.collection("withdrawals").document(w.id), mapOf("status" to WithdrawalStatus.REJECTED.name, "processedAt" to FieldValue.serverTimestamp()))
            .update(
                db.collection("wallets").document(w.uid), mapOf(
                    "available" to FieldValue.increment(w.amount),
                    "lastOp" to "REFUND", "lastTxId" to txRef.id, "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .set(txRef, mapOf("uid" to w.uid, "type" to "REFUND", "amount" to w.amount, "taskId" to null, "createdAt" to FieldValue.serverTimestamp()))
            .commit().await()
    }

    companion object {
        const val MAX_TOPUP = 1_000_000L
        const val MIN_WITHDRAW = 10_000L
    }
}
