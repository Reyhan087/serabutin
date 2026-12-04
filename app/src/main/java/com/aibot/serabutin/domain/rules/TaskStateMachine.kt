package com.aibot.serabutin.domain.rules

import com.aibot.serabutin.domain.model.TaskStatus
import com.aibot.serabutin.domain.model.TaskStatus.*

/** Siapa yang memicu aksi. Pengguna biasa bisa jadi poster di satu tugas dan worker di tugas lain. */
enum class Actor { POSTER, WORKER, ADMIN }

/**
 * Tabel transisi status tugas, sama dengan desain teknis.
 * Dipakai untuk menentukan tombol apa yang aktif. Penentu akhir tetap Security Rules.
 */
object TaskStateMachine {
    private val transitions: Map<Pair<TaskStatus, TaskStatus>, Set<Actor>> = mapOf(
        (DRAFT to OPEN) to setOf(Actor.POSTER),
        (OPEN to CANCELLED) to setOf(Actor.POSTER),
        (OPEN to IN_PROGRESS) to setOf(Actor.POSTER),
        (IN_PROGRESS to SUBMITTED) to setOf(Actor.WORKER),
        (REVISION to SUBMITTED) to setOf(Actor.WORKER),
        (SUBMITTED to REVISION) to setOf(Actor.POSTER),
        (SUBMITTED to COMPLETED) to setOf(Actor.POSTER, Actor.WORKER), // worker hanya setelah auto-approve
        (SUBMITTED to DISPUTED) to setOf(Actor.POSTER, Actor.WORKER),
        (REVISION to DISPUTED) to setOf(Actor.POSTER, Actor.WORKER),
        (DISPUTED to RESOLVED) to setOf(Actor.ADMIN),
    )

    fun canTransition(from: TaskStatus, to: TaskStatus, actor: Actor): Boolean =
        transitions[from to to]?.contains(actor) == true

    fun canRequestRevision(status: TaskStatus, revisionCount: Int, maxRevisions: Int): Boolean =
        status == SUBMITTED && revisionCount < maxRevisions

    /** Tombol Klaim Pembayaran untuk worker muncul setelah batas auto-approve. */
    fun canClaimPayment(status: TaskStatus, submittedAt: Long?, nowMillis: Long, autoApproveHours: Int): Boolean =
        status == SUBMITTED && submittedAt != null &&
            nowMillis >= submittedAt + autoApproveHours * 3_600_000L

    /** Status yang dananya masih ditahan (escrow). */
    fun isFundsHeld(status: TaskStatus): Boolean =
        status in setOf(OPEN, IN_PROGRESS, SUBMITTED, REVISION, DISPUTED)
}
