package org.openparentalguard.agent.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteHostTest {
    @Test fun `plain hosts and bracketed ipv6 are accepted`() {
        assertTrue(remoteHostValid("100.64.0.5"))
        assertTrue(remoteHostValid("dashboard.tailnet.ts.net"))
        assertTrue(remoteHostValid("[fd7a:115c:a1e0::1]"))
    }

    @Test fun `scheme path userinfo and spaces are refused`() {
        assertFalse(remoteHostValid(""))
        assertFalse(remoteHostValid("   "))
        assertFalse(remoteHostValid("https://100.64.0.5"))
        assertFalse(remoteHostValid("100.64.0.5/path"))
        assertFalse(remoteHostValid("user@100.64.0.5"))
        assertFalse(remoteHostValid("100.64.0.5 6"))
    }
}
