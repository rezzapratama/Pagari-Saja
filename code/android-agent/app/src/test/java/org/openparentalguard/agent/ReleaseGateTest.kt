package org.openparentalguard.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openparentalguard.agent.sync.ReleaseGate

/** Data anak hanya boleh dihapus setelah dashboard mengonfirmasi. */
class ReleaseGateTest {

    @Test
    fun noWipeWithoutConfirmation() {
        assertFalse(ReleaseGate.mayWipe(false))
    }

    @Test
    fun wipeAfterConfirmation() {
        assertTrue(ReleaseGate.mayWipe(true))
    }
}
