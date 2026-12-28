package org.openparentalguard.agent.ui

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R
import org.openparentalguard.agent.report.Diagnostics
import uniffi.opg_core.DiagnosticKey

@RunWith(AndroidJUnit4::class)
class ReportActivityTest {
    private fun launchReport(): ActivityScenario<ReportActivity> =
        ActivityScenario.launch(ReportActivity::class.java)

    private fun waitLoaded(scenario: ActivityScenario<ReportActivity>) {
        // Batas produksi 5 detik plus margin penjadwalan.
        val deadline = System.currentTimeMillis() + 6_500
        while (System.currentTimeMillis() < deadline) {
            var ready = false
            scenario.onActivity {
                ready = it.findViewById<View>(R.id.report_diagnostics).visibility == View.VISIBLE
            }
            if (ready) return
            Thread.sleep(25)
        }
        var ready = false
        scenario.onActivity {
            ready = it.findViewById<View>(R.id.report_diagnostics).visibility == View.VISIBLE
        }
        assertTrue("diagnostik harus selesai dimuat dalam batas 5 detik", ready)
    }

    private fun findCheckBox(root: View, text: String): CheckBox? {
        if (root is CheckBox && root.text.toString() == text) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findCheckBox(root.getChildAt(index), text)?.let { return it }
            }
        }
        return null
    }

    @Test
    fun unchecking_diagnostic_after_preview_invalidates_stale_report() {
        launchReport().use { scenario ->
            waitLoaded(scenario)
            scenario.onActivity { activity ->
                val observed = activity.findViewById<EditText>(R.id.report_observed)
                val expected = activity.findViewById<EditText>(R.id.report_expected)
                val preview = activity.findViewById<Button>(R.id.report_preview)
                val previewText = activity.findViewById<TextView>(R.id.report_preview_text)
                val send = activity.findViewById<Button>(R.id.report_send)
                val copy = activity.findViewById<Button>(R.id.report_copy)

                observed.setText("Aplikasi macet saat dibuka")
                expected.setText("Aplikasi terbuka normal")
                preview.performClick()
                assertTrue(previewText.isShown)
                assertTrue(send.isEnabled)
                assertTrue(copy.isEnabled)

                val item = Diagnostics.collect(activity).first { it.key == DiagnosticKey.DEVICE_MODEL }
                assertTrue(previewText.text.contains(item.value))
                val box = findCheckBox(
                    activity.window.decorView,
                    "${Diagnostics.label(activity, item.key)}: ${item.value}",
                )
                assertNotNull("checkbox diagnostik model perangkat harus ada", box)
                box!!.performClick()

                assertFalse("kirim harus nonaktif setelah diagnostik berubah", send.isEnabled)
                assertFalse("salin harus nonaktif setelah diagnostik berubah", copy.isEnabled)
                assertEquals(View.GONE, previewText.visibility)

                preview.performClick()
                assertTrue(previewText.isShown)
                assertFalse(
                    "diagnostik yang dihapus tidak boleh ada di pratinjau baru",
                    previewText.text.contains(item.value),
                )
            }
        }
    }

    @Test
    fun rotation_keeps_unchecked_diagnostic_and_invalidates_preview() {
        launchReport().use { scenario ->
            waitLoaded(scenario)
            scenario.onActivity { activity ->
                val observed = activity.findViewById<EditText>(R.id.report_observed)
                val expected = activity.findViewById<EditText>(R.id.report_expected)
                observed.setText("Aplikasi macet saat dibuka")
                expected.setText("Aplikasi terbuka normal")
                activity.findViewById<Button>(R.id.report_preview).performClick()
                assertTrue(activity.findViewById<TextView>(R.id.report_preview_text).isShown)

                val item = Diagnostics.collect(activity).first { it.key == DiagnosticKey.DEVICE_MODEL }
                val box = findCheckBox(
                    activity.window.decorView,
                    "${Diagnostics.label(activity, item.key)}: ${item.value}",
                )
                assertNotNull(box)
                box!!.performClick()
                assertFalse(box.isChecked)
            }

            scenario.recreate()
            waitLoaded(scenario)

            scenario.onActivity { activity ->
                val item = Diagnostics.collect(activity).first { it.key == DiagnosticKey.DEVICE_MODEL }
                val box = findCheckBox(
                    activity.window.decorView,
                    "${Diagnostics.label(activity, item.key)}: ${item.value}",
                )
                assertNotNull("checkbox diagnostik harus ada setelah rotasi", box)
                assertFalse("diagnostik yang dilepas harus tetap dilepas", box!!.isChecked)
                assertEquals(
                    "pratinjau lama harus hilang setelah rotasi",
                    View.GONE,
                    activity.findViewById<TextView>(R.id.report_preview_text).visibility,
                )
            }
        }
    }

    @Test
    fun diagnostics_help_is_visible_and_checkboxes_have_touch_target() {
        launchReport().use { scenario ->
            waitLoaded(scenario)
            scenario.onActivity { activity ->
                val help = activity.findViewById<TextView>(R.id.report_diagnostics_help)
                assertNotNull("bantuan diagnostik harus ada", help)
                assertTrue("bantuan diagnostik harus terlihat", help.isShown)
                assertEquals(
                    activity.getString(R.string.report_diagnostics_help),
                    help.text.toString(),
                )
                val item = Diagnostics.collect(activity).first { it.key == DiagnosticKey.DEVICE_MODEL }
                val box = findCheckBox(
                    activity.window.decorView,
                    "${Diagnostics.label(activity, item.key)}: ${item.value}",
                )
                assertNotNull(box)
                assertTrue(
                    "target sentuh checkbox minimal 48 dp",
                    box!!.minHeight >= activity.resources.getDimensionPixelSize(R.dimen.touch_target),
                )
            }
        }
    }

    @Test
    fun editing_after_preview_error_clears_stale_error() {
        launchReport().use { scenario ->
            scenario.onActivity { activity ->
                val observed = activity.findViewById<EditText>(R.id.report_observed)
                val expected = activity.findViewById<EditText>(R.id.report_expected)
                val preview = activity.findViewById<Button>(R.id.report_preview)
                val previewText = activity.findViewById<TextView>(R.id.report_preview_text)

                preview.performClick()
                assertTrue(previewText.isShown)
                assertNotNull(observed.error)

                observed.setText("Aplikasi macet")
                assertEquals(View.GONE, previewText.visibility)
                assertNull(observed.error)

                preview.performClick()
                assertTrue(previewText.isShown)
                assertNotNull(expected.error)

                expected.setText("Aplikasi terbuka normal")
                assertEquals(View.GONE, previewText.visibility)
                assertNull(expected.error)
                assertFalse(activity.findViewById<Button>(R.id.report_send).isEnabled)
            }
        }
    }
}
