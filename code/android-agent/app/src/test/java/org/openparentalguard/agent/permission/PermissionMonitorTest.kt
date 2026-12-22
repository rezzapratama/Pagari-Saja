package org.openparentalguard.agent.permission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.opg_core.PermissionAlert
import uniffi.opg_core.PermissionChange
import uniffi.opg_core.PermissionStatus

class PermissionMonitorTest {
    private fun alert(key: String) = PermissionAlert(
        "child-1",
        listOf(
            PermissionChange("accessibility", PermissionStatus.ACTIVE, PermissionStatus.INACTIVE),
        ),
        1uL,
        key,
    )

    @Test
    fun fresh_alert_is_sent_once() {
        assertEquals("sha256:a", PermissionMonitor.freshAlert(alert("sha256:a"), null)?.dedupeKey)
        assertNull(PermissionMonitor.freshAlert(alert("sha256:a"), "sha256:a"))
        assertEquals("sha256:b", PermissionMonitor.freshAlert(alert("sha256:b"), "sha256:a")?.dedupeKey)
    }

    @Test
    fun null_alert_stays_null() {
        assertNull(PermissionMonitor.freshAlert(null, "sha256:a"))
    }
}
