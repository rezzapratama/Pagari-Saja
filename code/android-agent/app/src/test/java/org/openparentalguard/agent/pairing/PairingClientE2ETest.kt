package org.openparentalguard.agent.pairing

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ujung-ke-ujung untuk pertukaran pairing: HTTPS nyata, pinning TOFU, JSON
 * permintaan, dan parsing respons. Handler Android tidak dipakai.
 */
class PairingClientE2ETest {

    @Test
    fun pairSendsCodeNamePurposeAndCapturesCertificate() {
        val held = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(held)
            .build()
        val server = MockWebServer()
        server.useHttps(serverCertificates.sslSocketFactory(), false)
        server.enqueue(
            MockResponse().setBody(
                """{"status":"paired","token":"tok-1","release_code":"rel-1"}""",
            ),
        )
        server.start()
        try {
            val result = PairingClient.doPair(
                host = "127.0.0.1",
                port = server.port,
                code = "042317",
                deviceName = "Pixel 7",
                childId = "cd".repeat(32),
                requiredPin = null,
            )
            assertTrue(result.success)
            assertEquals("tok-1", result.token)
            assertEquals("rel-1", result.releaseCode)
            assertEquals(TlsPinning.fingerprint(held.certificate), result.certPin)

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/pair", request.path)
            val body = JSONObject(request.body.readUtf8())
            assertEquals("042317", body.getString("code"))
            assertEquals("Pixel 7", body.getString("device_name"))
            assertEquals("cd".repeat(32), body.getString("child_id"))
            assertEquals("child", body.getString("purpose"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun aWrongPinIsRefused() {
        val held = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(held)
            .build()
        val server = MockWebServer()
        server.useHttps(serverCertificates.sslSocketFactory(), false)
        server.enqueue(MockResponse().setBody("""{"status":"paired","token":"tok-1"}"""))
        server.start()
        try {
            val refused = try {
                PairingClient.doPair(
                    host = "127.0.0.1",
                    port = server.port,
                    code = "042317",
                    deviceName = "Pixel 7",
                    childId = "cd".repeat(32),
                    requiredPin = "00".repeat(32),
                ).success
            } catch (_: javax.net.ssl.SSLHandshakeException) {
                false
            }
            assertEquals(false, refused)
        } finally {
            server.shutdown()
        }
    }
}
