package org.openparentalguard.agent.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemotePathTest {
    private fun target(
        lanOk: Boolean? = false,
        nodeUp: Boolean = true,
        host: String? = "100.64.0.5",
        token: String? = "tok",
        port: Int? = 48219,
        certPin: String? = "abc123",
    ) = remoteRetryTarget(lanOk, nodeUp, host, token, port, certPin)

    @Test fun `retries only after a lan failure with everything ready`() {
        assertEquals(RemoteRetryTarget("100.64.0.5", "tok", 48219, "abc123"), target())
    }

    @Test fun `never retries before a lan attempt or after lan success`() {
        assertNull(target(lanOk = null))
        assertNull(target(lanOk = true))
    }

    @Test fun `a stopped node blocks the retry`() {
        assertNull(target(nodeUp = false))
    }

    @Test fun `missing or invalid host blocks the retry`() {
        assertNull(target(host = null))
        assertNull(target(host = "https://100.64.0.5"))
        assertNull(target(host = " "))
    }

    @Test fun `missing token port or pin blocks the retry`() {
        assertNull(target(token = null))
        assertNull(target(port = null))
        assertNull(target(certPin = null))
    }
}
