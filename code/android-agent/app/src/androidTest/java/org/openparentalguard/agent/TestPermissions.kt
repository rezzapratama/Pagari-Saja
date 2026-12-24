package org.openparentalguard.agent

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

/** Grants a runtime permission after the connected test run installs a fresh APK. */
fun grantRuntimePermission(permission: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val command = "pm grant ${instrumentation.targetContext.packageName} $permission"
    ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
        .use { it.readBytes() }
}
