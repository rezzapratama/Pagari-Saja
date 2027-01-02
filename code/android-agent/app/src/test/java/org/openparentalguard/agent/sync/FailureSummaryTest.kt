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

class FailureSummaryTest {
    // Sample values only; the real token never appears in tests or logs.
    @Test
    fun summaryNeverCarriesTheUrlOrItsToken() {
        val e = FileNotFoundException("https://192.0.2.10:48219/rules?token=TEST-TOKEN-VALUE&code=TEST-CODE")
        val summary = failureSummary(e)
        assertEquals("FileNotFoundException", summary)
        assertFalse(summary.contains("TEST-TOKEN-VALUE"))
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

    // Guard: sync and pairing code must not log an exception or its message.
    @Test
    fun logCallsInSyncAndPairingPassOnlyTheSummary() {
        val dirs = listOf("src/main/java/org/openparentalguard/agent/sync", "src/main/java/org/openparentalguard/agent/pairing")
        dirs.forEach { assertTrue("guard folder missing: $it", File(it).isDirectory) }
        assertTrue("no .kt files found to guard", dirs.sumOf { d -> File(d).listFiles { f -> f.name.endsWith(".kt") }.orEmpty().size } > 0)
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
