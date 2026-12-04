package com.aibot.serabutin.domain.rules

import com.aibot.serabutin.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskStateMachineTest {
    @Test fun posterBisaTerbitkanDraf() =
        assertTrue(TaskStateMachine.canTransition(TaskStatus.DRAFT, TaskStatus.OPEN, Actor.POSTER))

    @Test fun workerTidakBisaBatalkanTugas() =
        assertFalse(TaskStateMachine.canTransition(TaskStatus.OPEN, TaskStatus.CANCELLED, Actor.WORKER))

    @Test fun revisiDitolakSaatKuotaHabis() =
        assertFalse(TaskStateMachine.canRequestRevision(TaskStatus.SUBMITTED, revisionCount = 2, maxRevisions = 2))

    @Test fun klaimSetelah72Jam() {
        val submitted = 0L
        assertFalse(TaskStateMachine.canClaimPayment(TaskStatus.SUBMITTED, submitted, 71 * 3_600_000L, 72))
        assertTrue(TaskStateMachine.canClaimPayment(TaskStatus.SUBMITTED, submitted, 72 * 3_600_000L, 72))
    }

    @Test fun biayaLayanan5Persen() {
        assertEquals(7_500L, FeeCalculator.fee(150_000, 5))
        assertEquals(142_500L, FeeCalculator.netForWorker(150_000, 5))
    }
}
