package com.aibot.serabutin.domain.model

// Model domain: data class Kotlin biasa, terpisah dari bentuk data Firestore.
// Semua uang memakai Long (rupiah, tanpa desimal).

data class User(
    val uid: String,
    val displayName: String,
    val photoUrl: String? = null,
    val city: String = "",
    val skills: List<String> = emptyList(),
    val businessName: String? = null,
    val level: Int = 1,            // 1 atau 2; L3 dihitung LevelRules
    val ratingSum: Long = 0,
    val ratingCount: Long = 0,
    val tasksCompleted: Long = 0,
    val suspended: Boolean = false,
)

enum class TaskType { ONLINE, ONSITE }

enum class TaskStatus(val label: String) {
    DRAFT("Draf"),
    OPEN("Terbuka"),
    IN_PROGRESS("Dikerjakan"),
    SUBMITTED("Ditinjau"),
    REVISION("Revisi"),
    COMPLETED("Selesai"),
    CANCELLED("Dibatalkan"),
    DISPUTED("Sengketa"),
    RESOLVED("Diputus Admin"),
}

data class GeoPoint(val lat: Double, val lng: Double)

data class Task(
    val id: String,
    val posterId: String,
    val posterName: String,
    val posterLevel: Int,
    val title: String,
    val description: String,
    val category: String,
    val type: TaskType,
    val pay: Long,
    val feePercent: Int,
    val feeAmount: Long,
    val startAt: Long,             // epoch millis
    val durationMin: Int,
    val location: GeoPoint? = null,
    val address: String? = null,
    val status: TaskStatus = TaskStatus.DRAFT,
    val workerId: String? = null,
    val revisionCount: Int = 0,
    val revisionNote: String? = null,
    val submittedAt: Long? = null,
    val createdAt: Long = 0,
    // Diisi kalau tugas dibuat dari "Pesan jasa"
    val serviceId: String? = null,
    val serviceOwnerId: String? = null,
    val photoUrls: List<String> = emptyList(),   // foto lampiran dari pemberi tugas (opsional, maks. 5)
)

enum class ApplicationStatus { PENDING, ACCEPTED, WITHDRAWN }

data class TaskApplication(
    val taskId: String,
    val workerId: String,
    val workerName: String,
    val workerLevel: Int,
    val workerRating: Double,
    val note: String,
    val status: ApplicationStatus = ApplicationStatus.PENDING,
    val workerTasksCompleted: Long = 0,
)

data class Proof(val round: Int, val photoUrls: List<String>, val note: String, val submittedAt: Long)

data class Wallet(val available: Long = 0, val held: Long = 0)

/** [sign] +1 berarti saldo tersedia bertambah, -1 berarti berkurang. */
enum class TxType(val label: String, val sign: Int) {
    TOPUP("Top-up", 1),
    HOLD("Dana ditahan untuk tugas", -1),
    RELEASE("Pembayaran tugas", 1),
    FEE("Biaya layanan", -1),
    REFUND("Pengembalian dana", 1),
    WITHDRAW("Tarik saldo", -1),
    SPLIT("Pembagian sengketa", 1),
}

data class Transaction(val id: String, val uid: String, val type: TxType, val amount: Long, val taskId: String?, val createdAt: Long)

enum class VerificationStatus(val label: String) {
    PENDING("Menunggu ditinjau Admin"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
}

data class Verification(
    val uid: String,
    val status: VerificationStatus,
    val reason: String? = null,
    val displayName: String = "",
    val city: String = "",
    val submittedAt: Long = 0,
)

data class Dispute(
    val id: String,
    val taskId: String,
    val openedBy: String,
    val reason: String,
    val evidenceUrls: List<String> = emptyList(),
    val resolved: Boolean = false,
    val workerPct: Int? = null,
    val posterPct: Int? = null,
    val openedByName: String = "",
    val taskTitle: String = "",
    val decisionNote: String? = null,
    val createdAt: Long = 0,
)

enum class WithdrawalStatus(val label: String) {
    REQUESTED("Diajukan"),
    DONE("Selesai"),
    REJECTED("Ditolak, saldo dikembalikan"),
}

data class Withdrawal(
    val id: String,
    val uid: String,
    val name: String,
    val amount: Long,
    val method: String,          // mis. "BCA" atau "GoPay"
    val accountNumber: String,
    val accountName: String,
    val status: WithdrawalStatus,
    val createdAt: Long,
)

/** Jasa yang ditawarkan penggarap. Dipesan dengan memasang tugas berisi data jasa ini. */
data class Service(
    val id: String,
    val ownerId: String,
    val ownerName: String,
    val ownerLevel: Int,
    val ownerPhotoUrl: String? = null,
    val title: String,
    val description: String,
    val category: String,
    val type: TaskType,
    val priceFrom: Long,
    val area: String = "",
    val active: Boolean = true,
    val createdAt: Long = 0,
    /** Paket harga (1..5). priceFrom = harga paket aktif termurah. */
    val packages: List<ServicePackage> = emptyList(),
    /** Pertanyaan yang wajib dijawab pemesan sebelum memesan (maks. 5). */
    val briefQuestions: List<String> = emptyList(),
    /** Yang perlu disiapkan pemesan. */
    val prepNote: String = "",
    /** Foto portofolio (maks. 5). */
    val photoUrls: List<String> = emptyList(),
) {
    val activePackages: List<ServicePackage> get() = packages.filter { it.active }
}

/** Satu paket harga di dalam jasa. */
data class ServicePackage(
    val name: String = "",
    val description: String = "",
    val price: Long = 0,
    val estimate: String = "",
    val revisions: Int? = null,
    val includes: List<String> = emptyList(),
    val active: Boolean = true,
)

enum class ReportStatus { OPEN, REMOVED, DISMISSED }

/** Laporan pengguna atas satu jasa: serviceReports/{serviceId}_{reporterId}. Ditinjau Admin. */
data class ServiceReport(
    val id: String,
    val serviceId: String,
    val serviceTitle: String,
    val ownerId: String,
    val ownerName: String,
    val reporterId: String,
    val reporterName: String,
    val reason: String,
    val detail: String,
    val status: ReportStatus,
    val createdAt: Long,
)

enum class OfferStatus(val label: String) {
    REQUESTED("Menunggu harga"),
    QUOTED("Harga dikirim"),
    ACCEPTED("Disetujui"),
    DECLINED("Ditolak penyedia"),
    CANCELLED("Dibatalkan"),
}

/**
 * Permintaan penawaran custom: offers/{id}. Pemesan mengirim brief, penyedia jasa membalas
 * dengan harga final dan estimasi, lalu pemesan menyetujui (lanjut memesan) atau menolak.
 */
data class Offer(
    val id: String,
    val serviceId: String,
    val serviceTitle: String,
    val ownerId: String,
    val ownerName: String,
    val requesterId: String,
    val requesterName: String,
    val brief: String,
    val status: OfferStatus,
    val price: Long? = null,
    val estimate: String = "",
    val quoteNote: String = "",
    val taskId: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)
