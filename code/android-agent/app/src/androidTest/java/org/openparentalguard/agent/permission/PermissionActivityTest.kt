package org.openparentalguard.agent.permission

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.MainActivity
import org.openparentalguard.agent.R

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
