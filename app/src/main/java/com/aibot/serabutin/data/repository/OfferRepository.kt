package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.Offer
import com.aibot.serabutin.domain.model.OfferStatus
import com.aibot.serabutin.domain.model.Service
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * offers/{id}: permintaan penawaran custom untuk satu jasa.
 * Alur status: REQUESTED -> QUOTED (penyedia kirim harga) -> ACCEPTED (pemesan setuju dan memesan);
 * REQUESTED -> DECLINED (penyedia menolak); REQUESTED/QUOTED -> CANCELLED (pemesan membatalkan/menolak harga).
 * Query tanpa orderBy; diurutkan di aplikasi.
 */
class OfferRepository(private val db: FirebaseFirestore) {
    private val offers = db.collection("offers")

    suspend fun request(service: Service, uid: String, requesterName: String, brief: String): String {
        val ref = offers.document()
        ref.set(
            mapOf(
                "serviceId" to service.id,
                "serviceTitle" to service.title,
                "ownerId" to service.ownerId,
                "ownerName" to service.ownerName,
                "requesterId" to uid,
                "requesterName" to requesterName,
                "brief" to brief,
                "status" to OfferStatus.REQUESTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return ref.id
    }

    fun observe(id: String): Flow<Offer?> = callbackFlow {
        val reg = offers.document(id).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.toOffer())
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(id: String): Offer? = offers.document(id).get().await().toOffer()

    /** Penawaran yang saya minta. */
    fun observeRequested(uid: String): Flow<List<Offer>> = observeList(offers.whereEqualTo("requesterId", uid))

    /** Permintaan yang masuk ke jasa saya. */
    fun observeIncoming(uid: String): Flow<List<Offer>> = observeList(offers.whereEqualTo("ownerId", uid))

    /** Penyedia jasa mengirim harga final. */
    suspend fun quote(id: String, price: Long, estimate: String, note: String) {
        offers.document(id).update(
            mapOf(
                "status" to OfferStatus.QUOTED.name,
                "price" to price,
                "estimate" to estimate,
                "quoteNote" to note,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun decline(id: String, note: String) {
        offers.document(id).update(
            mapOf("status" to OfferStatus.DECLINED.name, "quoteNote" to note, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun cancel(id: String) {
        offers.document(id).update(mapOf("status" to OfferStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    /** Dipanggil setelah tugas pesanan dari penawaran ini terbit. */
    suspend fun markAccepted(id: String, taskId: String) {
        offers.document(id).update(
            mapOf("status" to OfferStatus.ACCEPTED.name, "taskId" to taskId, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    private fun observeList(query: Query): Flow<List<Offer>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toOffer() }.sortedByDescending { it.updatedAt })
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toOffer(): Offer? {
        if (!exists()) return null
        return runCatching {
            val now = System.currentTimeMillis()
            Offer(
                id = id,
                serviceId = getString("serviceId").orEmpty(),
                serviceTitle = getString("serviceTitle").orEmpty(),
                ownerId = getString("ownerId").orEmpty(),
                ownerName = getString("ownerName").orEmpty(),
                requesterId = getString("requesterId").orEmpty(),
                requesterName = getString("requesterName").orEmpty(),
                brief = getString("brief").orEmpty(),
                status = runCatching { OfferStatus.valueOf(getString("status") ?: "REQUESTED") }.getOrDefault(OfferStatus.REQUESTED),
                price = getLong("price"),
                estimate = getString("estimate").orEmpty(),
                quoteNote = getString("quoteNote").orEmpty(),
                taskId = getString("taskId"),
                createdAt = getTimestamp("createdAt")?.toDate()?.time ?: now,
                updatedAt = getTimestamp("updatedAt")?.toDate()?.time ?: now,
            )
        }.getOrNull()
    }
}
