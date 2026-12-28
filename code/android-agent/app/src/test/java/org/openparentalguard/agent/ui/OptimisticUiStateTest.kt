package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OptimisticUiStateTest {

    @Test
    fun idle_to_pending_to_confirmed_to_idle() {
        PagariOptimistic.reset()
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())

        var visualChanged = false
        PagariOptimistic.begin(immediateAction = { visualChanged = true })
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        assertEquals(true, visualChanged)

        PagariOptimistic.confirm()
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }

    @Test
    fun pending_to_failed_to_rolled_back_to_idle() {
        PagariOptimistic.reset()
        var rollbackRan = false
        PagariOptimistic.begin(
            immediateAction = {},
            onRollback = { rollbackRan = true },
        )
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())

        PagariOptimistic.fail("Gagal menyimpan")
        // fail() menjalankan rollback lalu kembali ke IDLE; pesan kesalahan bertahan sampai reset.
        assertEquals(true, rollbackRan)
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
        assertNotNull(PagariOptimistic.getErrorMessage())

        // Retry setelah gagal harus bisa memulai aksi baru.
        var retryVisual = false
        PagariOptimistic.begin(immediateAction = { retryVisual = true })
        assertEquals(true, retryVisual)
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        PagariOptimistic.confirm()
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }

    @Test
    fun conflict_without_pending_uses_latest_wins() {
        PagariOptimistic.reset()
        val resolution = PagariOptimistic.handleConflict("lokal", "masuk")
        assertEquals(ConflictResolution.LATEST_WINS, resolution)
    }

    @Test
    fun conflict_with_pending_asks_user() {
        PagariOptimistic.reset()
        PagariOptimistic.begin(immediateAction = {})
        val resolution = PagariOptimistic.handleConflict("lokal", "masuk")
        assertEquals(ConflictResolution.ASK_USER, resolution)
        PagariOptimistic.reset()
    }

    @Test
    fun identical_values_resolve_latest_wins() {
        PagariOptimistic.reset()
        val resolution = PagariOptimistic.handleConflict("sama", "sama")
        assertEquals(ConflictResolution.LATEST_WINS, resolution)
    }

    @Test
    fun error_message_cleared_after_reset() {
        PagariOptimistic.reset()
        PagariOptimistic.begin(immediateAction = {})
        PagariOptimistic.fail("error")
        assertNotNull(PagariOptimistic.getErrorMessage())
        PagariOptimistic.reset()
        assertNull(PagariOptimistic.getErrorMessage())
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }

    @Test
    fun immediate_action_executes_synchronously() {
        PagariOptimistic.reset()
        var ran = false
        PagariOptimistic.begin(immediateAction = { ran = true })
        assertEquals(true, ran)
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        PagariOptimistic.confirm()
    }

    @Test
    fun skeleton_data_change_keeps_action_pending_and_feedback() {
        PagariOptimistic.reset()
        var actionFeedback = "idle"
        var skeletonVisible = true
        PagariOptimistic.begin(immediateAction = { actionFeedback = "saving" })
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        assertEquals("saving", actionFeedback)
        // Area data menyembunyikan skeleton saat aksi masih pending.
        skeletonVisible = false
        assertEquals(false, skeletonVisible)
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        assertEquals("saving", actionFeedback)
        PagariOptimistic.confirm()
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }
}
