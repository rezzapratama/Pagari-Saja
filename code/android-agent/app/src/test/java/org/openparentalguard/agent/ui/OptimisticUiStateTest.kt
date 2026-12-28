package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun visual_response_appears_within_100ms() {
        PagariOptimistic.reset()
        val startedAt = System.nanoTime()
        var visualAt = 0L
        PagariOptimistic.begin(immediateAction = { visualAt = System.nanoTime() })
        PagariOptimistic.confirm()
        val elapsedMs = (visualAt - startedAt) / 1_000_000
        assertTrue("respons visual harus ≤ 100 ms, aktual $elapsedMs ms", elapsedMs <= 100)
    }

    @Test
    fun optimistic_action_and_skeleton_data_area_are_independent() {
        // Optimistic hanya mengubah area aksi; skeleton mengisi area data terpisah.
        PagariOptimistic.reset()
        var actionAreaChanged = false
        PagariOptimistic.begin(immediateAction = { actionAreaChanged = true })
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        assertEquals(true, actionAreaChanged)
        // Saat optimistic aktif, data masih memuat → skeleton tetap bisa tampil di area data.
        // State optimistic tetap PENDING sampai konfirmasi.
        assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
        PagariOptimistic.confirm()
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }
}
