package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.ServicePackage
import com.aibot.serabutin.domain.model.TaskType
import com.aibot.serabutin.domain.model.User
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Isi formulir Tawarkan Jasa. */
data class ServiceInput(
    val title: String,
    val description: String,
    val category: String,
    val type: TaskType,
    val priceFrom: Long,
    val area: String,
    val packages: List<ServicePackage>,
    val briefQuestions: List<String>,
    val prepNote: String,
    val photoUrls: List<String>,
)

/**
 * Jasa: services/{id}. Semua pengguna masuk bisa melihat jasa yang aktif;
 * hanya pemiliknya yang bisa mengubah, menonaktifkan, atau menghapus.
 * Query sengaja tanpa orderBy (tidak perlu indeks gabungan); diurutkan di aplikasi.
 */
class ServiceRepository(private val db: FirebaseFirestore) {
    private val services = db.collection("services")

    fun observeActive(): Flow<List<Service>> = observe(services.whereEqualTo("active", true))

    fun observeMine(uid: String): Flow<List<Service>> = observe(services.whereEqualTo("ownerId", uid))

    fun observe(id: String): Flow<Service?> = callbackFlow {
        val reg = services.document(id).addSnapshotListener { snap, err ->
            if (err != null) { trySend(null); return@addSnapshotListener }
            trySend(snap?.toService())
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(id: String): Service? = services.document(id).get().await().toService()

    /** Buat jasa baru (id null) atau perbarui jasa milik sendiri. Mengembalikan id. */
    suspend fun save(id: String?, input: ServiceInput, owner: User): String {
        val data = mutableMapOf<String, Any?>(
            "ownerId" to owner.uid,
            "ownerName" to owner.displayName,
            "ownerLevel" to owner.level,
            "ownerPhotoUrl" to owner.photoUrl,
            "title" to input.title,
            "description" to input.description,
            "category" to input.category,
            "type" to input.type.name,
            "priceFrom" to input.priceFrom,
            "area" to input.area,
            "packages" to input.packages.map { it.toMap() },
            "briefQuestions" to input.briefQuestions,
            "prepNote" to input.prepNote,
            "photoUrls" to input.photoUrls,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return if (id == null) {
            val ref = services.document()
            data["active"] = true
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
            ref.id
        } else {
            services.document(id).update(data).await()
            id
        }
    }

    suspend fun setActive(id: String, active: Boolean) {
        services.document(id).update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun delete(id: String) {
        services.document(id).delete().await()
    }

    private fun observe(query: Query): Flow<List<Service>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toService() }.sortedByDescending { it.createdAt })
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toService(): Service? {
        if (!exists()) return null
        return runCatching {
            Service(
                id = id,
                ownerId = getString("ownerId").orEmpty(),
                ownerName = getString("ownerName").orEmpty(),
                ownerLevel = (getLong("ownerLevel") ?: 1L).toInt(),
                ownerPhotoUrl = getString("ownerPhotoUrl"),
                title = getString("title").orEmpty(),
                description = getString("description").orEmpty(),
                category = getString("category").orEmpty(),
                type = runCatching { TaskType.valueOf(getString("type") ?: "ONLINE") }.getOrDefault(TaskType.ONLINE),
                priceFrom = getLong("priceFrom") ?: 0L,
                area = getString("area").orEmpty(),
                active = getBoolean("active") ?: true,
                createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                packages = (get("packages") as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toPackage() },
                briefQuestions = (get("briefQuestions") as? List<*>).orEmpty().filterIsInstance<String>(),
                prepNote = getString("prepNote").orEmpty(),
                photoUrls = (get("photoUrls") as? List<*>).orEmpty().filterIsInstance<String>(),
            )
        }.getOrNull()
    }

    private fun ServicePackage.toMap(): Map<String, Any?> = mapOf(
        "name" to name,
        "description" to description,
        "price" to price,
        "estimate" to estimate,
        "revisions" to revisions,
        "includes" to includes,
        "active" to active,
    )

    private fun Map<*, *>.toPackage(): ServicePackage = ServicePackage(
        name = this["name"] as? String ?: "",
        description = this["description"] as? String ?: "",
        price = (this["price"] as? Number)?.toLong() ?: 0L,
        estimate = this["estimate"] as? String ?: "",
        revisions = (this["revisions"] as? Number)?.toInt(),
        includes = (this["includes"] as? List<*>).orEmpty().filterIsInstance<String>(),
        active = this["active"] as? Boolean ?: true,
    )
}
