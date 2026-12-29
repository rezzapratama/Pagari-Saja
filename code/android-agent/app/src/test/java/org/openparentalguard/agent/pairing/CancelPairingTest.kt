package org.openparentalguard.agent.pairing

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pembatalan pairing di telepon: POST /cancel-pair dengan token dan release code, lewat TLS yang dipin. */
class CancelPairingTest {

    private fun server(held: HeldCertificate): MockWebServer {
        val certificates = HandshakeCertificates.Builder().heldCertificate(held).build()
        return MockWebServer().apply {
            useHttps(certificates.sslSocketFactory(), false)
            start()
        }
    }

    private fun heldCert() = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()

    @Test
    fun cancelPostsTokenAndCodeToTheCancelEndpoint() {
        val held = heldCert()
        val server = server(held)
        server.enqueue(MockResponse().setBody("cancelled"))
        try {
            val ok = PairingClient.doCancel(
                host = "127.0.0.1",
                port = server.port,
                token = "tok-1",
                releaseCode = "rel-1",
                certPin = TlsPinning.fingerprint(held.certificate()),
            )
            assertTrue(ok)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/cancel-pair?token=tok-1&code=rel-1", request.path)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun cancelReportsFailureWhenTheDashboardRefuses() {
        val held = heldCert()
        val server = server(held)
        server.enqueue(MockResponse().setResponseCode(401).setBody("unauthorized"))
        try {
            val ok = PairingClient.doCancel("127.0.0.1", server.port, "tok-1", "salah", TlsPinning.fingerprint(held.certificate()))
            assertFalse(ok)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun cancelRefusesAnUnpinnedCertificate() {
        val held = heldCert()
        val server = server(held)
        server.enqueue(MockResponse().setBody("cancelled"))
        try {
            val ok = PairingClient.doCancel("127.0.0.1", server.port, "tok-1", "rel-1", certPin = "00".repeat(32))
            assertFalse(ok)
        } finally {
            server.shutdown()
        }
    }
}
