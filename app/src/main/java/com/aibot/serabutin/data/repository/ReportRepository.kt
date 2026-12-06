package com.aibot.serabutin.data.repository

import com.aibot.serabutin.domain.model.ReportStatus
import com.aibot.serabutin.domain.model.Service
import com.aibot.serabutin.domain.model.ServiceReport
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Alasan laporan yang bisa dipilih pelapor. */
val REPORT_REASONS = listOf(
    "Penipuan atau mencurigakan",
    "Spam",
    "Mengajak transaksi di luar aplikasi",
    "Konten tidak pantas",
    "Informasi tidak sesuai",
    "Alasan lainnya",
)

/**
 * serviceReports/{serviceId}_{reporterId}: satu laporan per pengguna per jasa.
 * Pengguna membuat laporan; Admin melihat antrian, lalu menolak laporan atau menghapus jasanya.
 */
class ReportRepository(private val db: FirebaseFirestore) {
    private val reports = db.collection("serviceReports")
    private val services = db.collection("services")

    private fun idFor(serviceId: String, uid: String) = "${serviceId}_$uid"

    suspend fun hasReported(serviceId: String, uid: String): Boolean =
        runCatching { reports.document(idFor(serviceId, uid)).get().await().exists() }.getOrDefault(false)

    suspend fun report(service: Service, uid: String, reporterName: String, reason: String, detail: String) {
        reports.document(idFor(service.id, uid)).set(
            mapOf(
                "serviceId" to service.id,
                "serviceTitle" to service.title,
                "ownerId" to service.ownerId,
                "ownerName" to service.ownerName,
                "reporterId" to uid,
                "reporterName" to reporterName,
                "reason" to reason,
                "detail" to detail,
                "status" to ReportStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /** Antrian Admin: laporan yang belum ditinjau, terbaru di atas. */
    fun observeOpen(): Flow<List<ServiceReport>> = callbackFlow {
        val reg = reports.whereEqualTo("status", ReportStatus.OPEN.name).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toReport() }.sortedByDescending { it.createdAt })
        }
        awaitClose { reg.remove() }
    }

    /** Laporan ditolak (jasa tetap tayang). */
    suspend fun dismiss(reportId: String, note: String) {
        reports.document(reportId).update(
            mapOf("status" to ReportStatus.DISMISSED.name, "adminNote" to note, "resolvedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    /**
     * Laporan terbukti: jasa dihapus dan semua laporan terbuka untuk jasa itu ditutup.
     * Mengembalikan id pelapor supaya bisa diberi notifikasi.
     */
    suspend fun removeService(serviceId: String, note: String): List<String> {
        val open = reports.whereEqualTo("serviceId", serviceId).get().await().documents
            .filter { it.getString("status") == ReportStatus.OPEN.name }
        val batch = db.batch()
        batch.delete(services.document(serviceId))
        open.forEach { doc ->
            batch.update(
                doc.reference,
                mapOf("status" to ReportStatus.REMOVED.name, "adminNote" to note, "resolvedAt" to FieldValue.serverTimestamp()),
            )
        }
        batch.commit().await()
        return open.mapNotNull { it.getString("reporterId") }
    }

    private fun DocumentSnapshot.toReport(): ServiceReport? = runCatching {
        ServiceReport(
            id = id,
            serviceId = getString("serviceId").orEmpty(),
            serviceTitle = getString("serviceTitle").orEmpty(),
            ownerId = getString("ownerId").orEmpty(),
            ownerName = getString("ownerName").orEmpty(),
            reporterId = getString("reporterId").orEmpty(),
            reporterName = getString("reporterName").orEmpty(),
            reason = getString("reason").orEmpty(),
            detail = getString("detail").orEmpty(),
            status = runCatching { ReportStatus.valueOf(getString("status") ?: "OPEN") }.getOrDefault(ReportStatus.OPEN),
            createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }.getOrNull()
}
