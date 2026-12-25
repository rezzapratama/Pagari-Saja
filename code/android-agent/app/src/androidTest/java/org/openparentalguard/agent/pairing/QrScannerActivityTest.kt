package org.openparentalguard.agent.pairing

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R

@RunWith(AndroidJUnit4::class)
class QrScannerActivityTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        // Instrumentasi berjalan di proses target; mencabut izin di sini mematikan runner.
        if (context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.CAMERA)
        }
    }

    @Test
    fun denied_camera_shows_retry_and_manual_with_live_announcement() {
        ActivityScenario.launch(QrScannerActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.onRequestPermissionsResult(
                    QrScannerActivity.REQUEST_CAMERA,
                    arrayOf(Manifest.permission.CAMERA),
                    intArrayOf(PackageManager.PERMISSION_DENIED),
                )
                assertEquals(View.VISIBLE, activity.findViewById<Button>(R.id.qr_retry).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<Button>(R.id.qr_manual).visibility)
                val message = activity.findViewById<TextView>(R.id.qr_message)
                assertEquals(activity.getString(R.string.qr_camera_denied), message.text.toString())
                assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, message.accessibilityLiveRegion)
            }
        }
    }

    @Test
    fun granted_retry_clears_error_and_restores_camera_hint() {
        ActivityScenario.launch(QrScannerActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.onRequestPermissionsResult(
                    QrScannerActivity.REQUEST_CAMERA,
                    arrayOf(Manifest.permission.CAMERA),
                    intArrayOf(PackageManager.PERMISSION_DENIED),
                )
                val retry = activity.findViewById<Button>(R.id.qr_retry)
                val message = activity.findViewById<TextView>(R.id.qr_message)

                retry.performClick()

                assertEquals(View.GONE, retry.visibility)
                assertEquals(activity.getString(R.string.qr_camera_hint), message.text.toString())
            }
        }
    }

    @Test
    fun camera_start_failure_keeps_retry_and_shows_failure_message() {
        ActivityScenario.launch(QrScannerActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val retry = activity.findViewById<Button>(R.id.qr_retry)
                val message = activity.findViewById<TextView>(R.id.qr_message)
                val failed = activity.getString(R.string.qr_camera_failed)

                activity.showCameraError(failed)

                assertEquals(View.VISIBLE, retry.visibility)
                assertEquals(failed, message.text.toString())
                assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, message.accessibilityLiveRegion)
            }
        }
    }
}
