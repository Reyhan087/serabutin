package com.aibot.serabutin.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class CheckIn(val lat: Double, val lng: Double, val accuracyM: Double, val distanceM: Double, val at: Long)

data class SafeEvent(val type: String, val at: Long)

/** safeSessions/{taskId}: jejak Mode Aman untuk tugas tatap muka. */
data class SafeSession(
    val taskId: String,
    val workerId: String,
    val posterId: String,
    val checkIn: CheckIn? = null,
    val events: List<SafeEvent> = emptyList(),
)

data class EmergencyContact(val name: String, val phone: String)

class SafeSessionRepository(private val db: FirebaseFirestore) {
    private fun ref(taskId: String) = db.collection("safeSessions").document(taskId)

    fun observe(taskId: String): Flow<SafeSession?> = callbackFlow {
        val reg = ref(taskId).addSnapshotListener { snap, err ->
            if (err != null || snap == null || !snap.exists()) { trySend(null); return@addSnapshotListener }
            @Suppress("UNCHECKED_CAST")
            val c = snap.get("checkIn") as? Map<String, Any?>
            @Suppress("UNCHECKED_CAST")
            val ev = (snap.get("events") as? List<Map<String, Any?>>).orEmpty()
            trySend(
                SafeSession(
                    taskId = taskId,
                    workerId = snap.getString("workerId").orEmpty(),
                    posterId = snap.getString("posterId").orEmpty(),
                    checkIn = c?.let {
                        CheckIn(
                            lat = (it["lat"] as? Number)?.toDouble() ?: 0.0,
                            lng = (it["lng"] as? Number)?.toDouble() ?: 0.0,
                            accuracyM = (it["accuracyM"] as? Number)?.toDouble() ?: 0.0,
                            distanceM = (it["distanceM"] as? Number)?.toDouble() ?: 0.0,
                            at = (it["at"] as? Timestamp)?.toDate()?.time ?: 0L,
                        )
                    },
                    events = ev.map { SafeEvent(it["type"] as? String ?: "", (it["at"] as? Timestamp)?.toDate()?.time ?: 0L) },
                )
            )
        }
        awaitClose { reg.remove() }
    }

    /** Dibuat penggarap saat pertama membuka Mode Aman. Tidak apa-apa dipanggil berulang. */
    suspend fun ensureCreated(taskId: String, workerId: String, posterId: String) {
        val doc = ref(taskId).get().await()
        if (doc.exists()) return
        ref(taskId).set(
            mapOf(
                "workerId" to workerId,
                "posterId" to posterId,
                "events" to emptyList<Any>(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /** Simpan check-in. [effectiveDistanceM] = jarak dikurangi toleransi akurasi GPS (maks. 50 m). */
    suspend fun checkIn(taskId: String, lat: Double, lng: Double, accuracyM: Double, effectiveDistanceM: Double) {
        val now = Timestamp.now()
        ref(taskId).update(
            mapOf(
                "checkIn" to mapOf(
                    "lat" to lat, "lng" to lng,
                    "accuracyM" to accuracyM, "distanceM" to effectiveDistanceM,
                    "at" to FieldValue.serverTimestamp(),
                ),
                "lastLocation" to mapOf("lat" to lat, "lng" to lng, "at" to now),
                "events" to FieldValue.arrayUnion(mapOf("type" to "CHECKIN", "at" to now)),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /** Catat tombol darurat ditekan (dipakai Admin saat sengketa). */
    suspend fun logEmergency(taskId: String, lat: Double?, lng: Double?) {
        val now = Timestamp.now()
        val data = mutableMapOf<String, Any>(
            "events" to FieldValue.arrayUnion(mapOf("type" to "EMERGENCY_TAP", "at" to now)),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (lat != null && lng != null) data["lastLocation"] = mapOf("lat" to lat, "lng" to lng, "at" to now)
        ref(taskId).update(data).await()
    }

    /** Kontak darurat milik pengguna sendiri (users/{uid}/private/profile). */
    suspend fun getEmergencyContact(uid: String): EmergencyContact? {
        val doc = db.collection("users").document(uid).collection("private").document("profile").get().await()
        @Suppress("UNCHECKED_CAST")
        val m = doc.get("emergencyContact") as? Map<String, Any?> ?: return null
        val phone = (m["phone"] as? String).orEmpty()
        if (phone.isBlank()) return null
        return EmergencyContact((m["name"] as? String).orEmpty(), phone)
    }
}
