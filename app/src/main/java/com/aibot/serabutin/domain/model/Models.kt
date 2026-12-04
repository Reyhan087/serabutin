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
    val submittedAt: Long? = null,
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
)

data class Proof(val round: Int, val photoUrls: List<String>, val note: String, val submittedAt: Long)

data class Wallet(val available: Long = 0, val held: Long = 0)

enum class TxType { TOPUP, HOLD, RELEASE, FEE, REFUND, WITHDRAW, SPLIT }

data class Transaction(val id: String, val uid: String, val type: TxType, val amount: Long, val taskId: String?, val createdAt: Long)

enum class VerificationStatus { PENDING, APPROVED, REJECTED }

data class Verification(val uid: String, val status: VerificationStatus, val reason: String? = null)

data class Dispute(
    val id: String,
    val taskId: String,
    val openedBy: String,
    val reason: String,
    val evidenceUrls: List<String> = emptyList(),
    val resolved: Boolean = false,
    val workerPct: Int? = null,
    val posterPct: Int? = null,
)
