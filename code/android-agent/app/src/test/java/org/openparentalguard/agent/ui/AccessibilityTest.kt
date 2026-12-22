package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccessibilityTest {
    @Test
    fun rowDescriptionJoinsOnlyPresentParts() {
        assertEquals("Izin lokasi", rowDescription("Izin lokasi"))
        assertEquals("Izin lokasi. Aktif", rowDescription("Izin lokasi", status = "Aktif"))
        assertEquals(
            "Izin lokasi. Butuh akses. Tidak aktif",
            rowDescription("Izin lokasi", "Butuh akses", "Tidak aktif"),
        )
        assertEquals("A. B. C", rowDescription("A.", "B", "C."))
    }

    @Test
    fun announcementGateDropsRepeats() {
        val gate = AnnouncementGate()
        assertEquals("Menghubungkan", gate.take("Menghubungkan"))
        assertNull(gate.take("Menghubungkan"))
        assertEquals("Terhubung", gate.take("Terhubung"))
        assertNull(gate.take(null))
    }
}
