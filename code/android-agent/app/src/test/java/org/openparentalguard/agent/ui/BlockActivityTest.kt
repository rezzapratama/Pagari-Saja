package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockActivityTest {
    @Test
    fun everyReasonHasAnIndonesianExplanation() {
        val reasons = listOf("time_limit_exceeded", "downtime", "blocked_package", "lainnya")
        for (reason in reasons) {
            val message = BlockActivity.messageFor(reason)
            assertTrue("alasan $reason harus punya pesan", message.isNotBlank())
            assertTrue("pesan $reason harus bahasa Indonesia", message.contains("ini") || message.contains("orang tua") || message.contains("Waktu"))
        }
        assertNotEquals(BlockActivity.messageFor("downtime"), BlockActivity.messageFor("time_limit_exceeded"))
    }

    @Test
    fun unknownReasonFallsBackToTheGenericExplanation() {
        assertEquals(BlockActivity.messageFor("tidak-dikenal"), BlockActivity.messageFor(""))
    }

    @Test
    fun focusMessageShowsRemainingTimeAndEndTime() {
        val indonesian = BlockActivity.focusMessage(65_000, "19.30", LanguageStore.DEFAULT)
        assertEquals("Mode fokus aktif. Sisa 01:05, berakhir pukul 19.30.", indonesian)
        val english = BlockActivity.focusMessage(65_000, "19:30", "en")
        assertEquals("Focus mode is on. 01:05 left, ends at 19:30.", english)
        val malay = BlockActivity.focusMessage(65_000, "19:30", "ms-MY")
        assertEquals("Mod fokus aktif. Baki 01:05, tamat pukul 19:30.", malay)
    }
}
