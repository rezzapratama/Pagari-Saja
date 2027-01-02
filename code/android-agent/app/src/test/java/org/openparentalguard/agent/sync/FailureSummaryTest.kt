package org.openparentalguard.agent.sync

import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URL
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Finds every Log.* call (also multi-line) and returns the calls that log an exception or its text.
internal fun offendingLogCalls(text: String): List<String> {
    val leaky = listOf(
        Regex(""",\s*e,?\s*\)$"""),
        Regex("""\be\.message\b"""),
        Regex("""\be\.toString\(\)"""),
        Regex("""\be\.stackTraceToString\(\)"""),
        Regex("\\\$e\\b"),
        Regex("\\\$\\{e\\}"),
    )
    return Regex("""\bLog\.[vdiwe]\(""").findAll(text).mapNotNull { m ->
        var depth = 0
        var end = -1
        for (i in m.range.last until text.length) {
            if (text[i] == '(') depth++
            if (text[i] == ')') depth--
            if (depth == 0) { end = i; break }
        }
        if (end < 0) return@mapNotNull null
        val call = text.substring(m.range.first, end + 1)
        if (leaky.any { it.containsMatchIn(call.trimEnd()) }) call else null
    }.toList()
}

// Exception text used anywhere in a file (a message, a string, a log), by catch-variable name.
// `_` catches are skipped; the name is taken from each `catch (name: Type)` in the file.
internal fun exceptionTextLeaks(text: String): List<String> {
    val names = Regex("""catch\s*\(\s*(\w+)\s*:""").findAll(text).map { it.groupValues[1] }.filter { it != "_" }.toSet()
    val lines = text.lines()
    return names.flatMap { n ->
        listOf(
            Regex("""\b$n\.message\b"""),
            Regex("""\b$n\.toString\(\)"""),
            Regex("""\b$n\.stackTraceToString\(\)"""),
            Regex("\\$$n\\b"),
            Regex("\\$\\{$n\\}"),
        ).flatMap { r -> lines.filter { r.containsMatchIn(it) }.map { it.trim() } }
    }
}

class FailureSummaryTest {
    // Sample values only; the real token never appears in tests or logs.
    @Test
    fun summaryNeverCarriesTheUrlOrItsToken() {
        val e = FileNotFoundException("https://192.0.2.10:48219/rules?token=TEST-TOKEN-VALUE&code=TEST-CODE")
        val summary = failureSummary(e)
        assertEquals("FileNotFoundException", summary)
        assertFalse(summary.contains("TEST-TOKEN-VALUE"))
    }

    // An anonymous exception has no simple name; the summary must still be non-empty.
    @Test
    fun anonymousExceptionFallsBackToItsFullClassName() {
        val e = object : Throwable("x") {}
        val summary = failureSummary(e)
        assertTrue(summary.isNotEmpty())
        assertEquals(e.javaClass.name, summary)
        assertEquals("", e.javaClass.simpleName)
    }

    // Proof on the JVM of the leak pattern: a read of inputStream on a 500 (same pattern
    // as pullRules, which is not called here) throws an exception whose message carries the URL.
    @Test
    fun httpErrorMessageCarriesTheTokenThatTheSummaryDrops() {
        // Plain socket server: answers 500 to any request (android.jar has no com.sun httpserver).
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 5000
            thread {
                server.accept().use { sock ->
                    sock.getInputStream().read(ByteArray(4096))
                    sock.getOutputStream().write("HTTP/1.1 500 Internal Server Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                }
            }
            val url = "http://127.0.0.1:${server.localPort}/rules?token=TEST-TOKEN-VALUE"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 5000; readTimeout = 5000 }
            val e = try {
                runCatching { conn.inputStream.bufferedReader().use { it.readText() } }.exceptionOrNull()
            } finally {
                conn.disconnect()
            }
            assertTrue("expected an exception from HTTP 500", e != null)
            assertTrue("JVM message should carry the token: ${e?.message}", e?.message.orEmpty().contains("TEST-TOKEN-VALUE"))
            assertFalse(failureSummary(e!!).contains("TEST-TOKEN-VALUE"))
            assertEquals("IOException", failureSummary(e))
        }
    }

    // Guard: sync and pairing code must not log an exception, its message, or its text.
    @Test
    fun logCallsInSyncAndPairingPassOnlyTheSummary() {
        val dirs = listOf("src/main/java/org/openparentalguard/agent/sync", "src/main/java/org/openparentalguard/agent/pairing")
        dirs.forEach { assertTrue("guard folder missing: $it", File(it).isDirectory) }
        val files = dirs.flatMap { d -> File(d).listFiles { f -> f.name.endsWith(".kt") }.orEmpty().toList() }
        assertTrue("no .kt files found to guard", files.isNotEmpty())
        val offenders = files.flatMap { f -> offendingLogCalls(f.readText()).map { "${f.name}: ${it.replace('\n', ' ').trim()}" } }
        assertTrue("log calls must use failureSummary(e): $offenders", offenders.isEmpty())
    }

    // Negative fixtures: every leaking form must be caught, and the safe form must pass.
    @Test
    fun guardCatchesEveryLeakingForm() {
        val leaking = listOf(
            "Log.w(TAG, \"failed\", e)",
            "Log.w(\n    TAG,\n    \"failed\",\n    e,\n)",
            "Log.w(TAG, \"LAN sync failed: \$e\")",
            "Log.w(TAG, \"LAN sync failed: \${e}\")",
            "Log.w(TAG, e.stackTraceToString())",
            "Log.w(\n    TAG,\n    e.message,\n)",
            "Log.e(TAG, e.toString())",
        )
        leaking.forEach { assertTrue("guard missed: $it", offendingLogCalls(it).isNotEmpty()) }
        val safe = "Log.w(TAG, \"failed: \${failureSummary(e)}\")"
        assertTrue("guard flagged the safe form", offendingLogCalls(safe).isEmpty())
    }

    // Exception text must not reach a PairingResult message, a string, or a log in sync/ or pairing/.
    @Test
    fun exceptionTextStaysOutOfSyncAndPairing() {
        val dirs = listOf("src/main/java/org/openparentalguard/agent/sync", "src/main/java/org/openparentalguard/agent/pairing")
        val offenders = dirs.flatMap { d -> File(d).listFiles { f -> f.name.endsWith(".kt") }.orEmpty().toList() }
            .flatMap { f -> exceptionTextLeaks(f.readText()).map { "${f.name}: $it" } }
        assertTrue("exception text must not be shown or stored: $offenders", offenders.isEmpty())
    }

    @Test
    fun exceptionGuardCatchesLeaksInMessagesAndStrings() {
        val leaks = listOf(
            "catch (e: Exception) {\n    PairingResult(false, null, \"connection failed: \${e.message}\")\n}",
            "catch (ex: Exception) {\n    show(ex.toString())\n}",
            "catch (e: Exception) {\n    show(\"failed: \$e\")\n}",
            "catch (e: Exception) {\n    show(e.stackTraceToString())\n}",
        )
        leaks.forEach { assertTrue("guard missed: $it", exceptionTextLeaks(it).isNotEmpty()) }
        val safe = "catch (e: Exception) {\n    PairingResult(false, null, \"connection failed (\${failureSummary(e)})\")\n    LastErrorStore.record(e.javaClass.simpleName)\n}"
        assertTrue("guard flagged the safe form", exceptionTextLeaks(safe).isEmpty())
    }
}
