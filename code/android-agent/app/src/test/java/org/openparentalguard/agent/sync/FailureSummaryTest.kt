package org.openparentalguard.agent.sync

import java.io.File
import java.io.FileNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureSummaryTest {
    // Sample values only; the real token never appears in tests or logs.
    @Test
    fun summaryNeverCarriesTheUrlOrItsToken() {
        val e = FileNotFoundException("https://192.0.2.10:48219/rules?token=TEST-TOKEN-VALUE&code=TEST-CODE")
        val summary = failureSummary(e)
        assertEquals("FileNotFoundException", summary)
        assertFalse(summary.contains("TEST-TOKEN-VALUE"))
    }

    // Guard: sync and pairing code must not log an exception or its message.
    @Test
    fun logCallsInSyncAndPairingPassOnlyTheSummary() {
        val dirs = listOf("src/main/java/org/openparentalguard/agent/sync", "src/main/java/org/openparentalguard/agent/pairing")
        val offenders = dirs.flatMap { dir ->
            File(dir).listFiles { f -> f.name.endsWith(".kt") }.orEmpty().flatMap { f ->
                f.readLines()
                    .filter { line -> Regex("""Log\.[wed]\(.*,\s*e\)""").containsMatchIn(line) || Regex("""\be\.message\b""").containsMatchIn(line) }
                    .map { "${f.name}: ${it.trim()}" }
            }
        }
        assertTrue("log calls must use failureSummary(e): $offenders", offenders.isEmpty())
    }
}
