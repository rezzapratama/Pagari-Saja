package org.openparentalguard.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openparentalguard.agent.service.shouldWarnBeforeLimit
import uniffi.opg_core.AppAction

class AppLimitWarningTest {
    @Test
    fun warnsOnlyWhileTheAppIsStillAllowedAndNearItsLimit() {
        assertTrue(shouldWarnBeforeLimit(AppAction.ALLOW, true))
        assertFalse(shouldWarnBeforeLimit(AppAction.CLOSE, true))
        assertFalse(shouldWarnBeforeLimit(AppAction.ALLOW, false))
    }
}
