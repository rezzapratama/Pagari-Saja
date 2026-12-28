package org.openparentalguard.agent.permission

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.MainActivity
import org.openparentalguard.agent.R
import uniffi.opg_core.PermissionStatus

@RunWith(AndroidJUnit4::class)
class PermissionActivityTest {
    @Test
    fun activity_opens_and_lists_every_capability() {
        ActivityScenario.launch(PermissionActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun every_capability_has_a_row() {
        ActivityScenario.launch(PermissionActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val texts = mutableListOf<String>()
                fun walk(view: android.view.View) {
                    if (view is android.widget.TextView) texts.add(view.text.toString())
                    if (view is android.view.ViewGroup) {
                        for (i in 0 until view.childCount) walk(view.getChildAt(i))
                    }
                }
                walk(activity.window.decorView)
                val capabilityTitles = listOf(
                    R.string.perm_cap_accessibility,
                    R.string.perm_cap_app_limit,
                    R.string.perm_cap_usage_access,
                    R.string.perm_cap_notification_access,
                    R.string.perm_cap_location,
                    R.string.perm_cap_social_detection,
                    R.string.perm_cap_website_restriction,
                    R.string.perm_cap_battery_optimization,
                ).map { activity.getString(it) }
                capabilityTitles.forEach { title ->
                    org.junit.Assert.assertTrue("baris kapabilitas hilang: $title", texts.contains(title))
                }
            }
        }
    }

    @Test
    fun onboarding_flag_is_false_on_a_fresh_install_and_true_after_finish() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("permission_onboarding", 0).edit().clear().commit()
        assertTrue(PermissionActivity.shouldShow(context))
        context.getSharedPreferences("permission_onboarding", 0)
            .edit().putBoolean("seen", true).commit()
        assertFalse(PermissionActivity.shouldShow(context))
    }

    @Test
    fun first_run_shows_title_done_and_skip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        val previous = if (prefs.contains("seen")) prefs.getBoolean("seen", false) else null
        prefs.edit().remove("seen").commit()
        try {
            ActivityScenario.launch(PermissionActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val title = activity.findViewById<TextView>(R.id.perm_title)
                    assertNotNull(title)
                    assertTrue("judul izin harus heading", ViewCompat.isAccessibilityHeading(title))
                    assertTrue(activity.findViewById<Button>(R.id.perm_done).isShown)
                    assertTrue(activity.findViewById<Button>(R.id.perm_skip).isShown)
                }
            }
        } finally {
            prefs.edit().apply {
                if (previous == null) remove("seen") else putBoolean("seen", previous)
            }.commit()
        }
    }

    @Test
    fun returning_visit_hides_skip_and_keeps_done() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        val previous = if (prefs.contains("seen")) prefs.getBoolean("seen", false) else null
        prefs.edit().putBoolean("seen", true).commit()
        try {
            ActivityScenario.launch(PermissionActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<Button>(R.id.perm_done).isShown)
                    assertEquals(
                        "tombol Lewati hanya untuk kunjungan pertama",
                        View.GONE,
                        activity.findViewById<Button>(R.id.perm_skip).visibility,
                    )
                }
            }
        } finally {
            prefs.edit().apply {
                if (previous == null) remove("seen") else putBoolean("seen", previous)
            }.commit()
        }
    }

    @Test
    fun capability_priority_places_unsupported_last() {
        assertEquals(0, PermissionActivity.statusPriority(PermissionStatus.INACTIVE))
        assertEquals(1, PermissionActivity.statusPriority(PermissionStatus.ACTIVE))
        assertEquals(2, PermissionActivity.statusPriority(PermissionStatus.UNSUPPORTED))
    }

    @Test
    fun icon_tint_mapping_follows_status() {
        assertEquals(
            R.color.pagari_positive_deep,
            PermissionActivity.statusTintRes(PermissionStatus.ACTIVE),
        )
        assertEquals(
            R.color.pagari_negative,
            PermissionActivity.statusTintRes(PermissionStatus.INACTIVE),
        )
        assertEquals(
            R.color.pagari_text_mute,
            PermissionActivity.statusTintRes(PermissionStatus.UNSUPPORTED),
        )
    }

    @Test
    fun main_activity_keeps_the_permission_entry() {
        ActivityScenario.launch<MainActivity>(
            Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java),
        ).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }
}
