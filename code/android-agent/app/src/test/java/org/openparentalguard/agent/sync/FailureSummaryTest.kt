package org.openparentalguard.agent.sync

import java.io.FileNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FailureSummaryTest {
    // Sample values only; the real token never appears in tests or logs.
    @Test
    fun summaryNeverCarriesTheUrlOrItsToken() {
        val e = FileNotFoundException("https://192.0.2.10:48219/rules?token=TEST-TOKEN-VALUE&code=TEST-CODE")
        val summary = failureSummary(e)
        assertEquals("FileNotFoundException", summary)
        assertFalse(summary.contains("TEST-TOKEN-VALUE"))
        assertFalse(summary.contains("https"))
    }
}
