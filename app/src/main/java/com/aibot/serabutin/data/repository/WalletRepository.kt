package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.Transaction
import com.aibot.serabutin.domain.model.TxType
import com.aibot.serabutin.domain.model.Wallet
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

    companion object {
        const val MAX_TOPUP = 1_000_000L
    }
}
