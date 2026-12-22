package org.openparentalguard.agent.permission

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PermissionMonitorTest {
    @Test
    fun check_produces_a_valid_snapshot_and_no_repeat_alert() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("permission_monitor", 0).edit().clear().commit()
        val first = PermissionMonitor.check(context, 1_000)
        assertNotNull(first.snapshot)
        val second = PermissionMonitor.check(context, 2_000)
        assertNull(second.alert)
    }
}
