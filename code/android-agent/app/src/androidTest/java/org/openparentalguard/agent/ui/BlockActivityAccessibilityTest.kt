package org.openparentalguard.agent.ui

import android.app.Instrumentation
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R

/** Menguji properti aksesibilitas layar blokir yang dibaca TalkBack. */
@RunWith(AndroidJUnit4::class)
class BlockActivityAccessibilityTest {
    private fun launch(reason: String = "blocked_package"): ActivityScenario<BlockActivity> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return ActivityScenario.launch(
            BlockActivity.intent(context, reason, "com.example.test"),
        )
    }

    private fun walk(root: View, visit: (View) -> Unit) {
        visit(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) walk(root.getChildAt(index), visit)
        }
    }

    @Test
    fun every_clickable_view_has_a_label() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                walk(activity.window.decorView) { view ->
                    if (view.isClickable) {
                        val label = view.contentDescription?.toString().orEmpty().ifEmpty {
                            (view as? TextView)?.text?.toString().orEmpty()
                        }
                        assertTrue("klik tanpa label: ${view::class.java.simpleName}", label.isNotBlank())
                    }
                }
            }
        }
    }

    @Test
    fun title_is_a_heading_and_icon_is_decorative() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                var title: TextView? = null
                var icon: ImageView? = null
                walk(activity.window.decorView) { view ->
                    if (view is TextView && view.text.toString() == activity.getString(R.string.block_title)) {
                        title = view
                    }
                    if (view is ImageView) icon = view
                }
                assertNotNull("judul blokir tidak ditemukan", title)
                assertTrue("judul harus heading", ViewCompat.isAccessibilityHeading(title!!))
                assertNotNull("ikon blokir tidak ditemukan", icon)
                assertTrue("ikon harus dekoratif", icon!!.contentDescription == null)
            }
        }
    }

    @Test
    fun no_stop_control_exists() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                walk(activity.window.decorView) { view ->
                    val label = (
                        view.contentDescription?.toString().orEmpty() + " " +
                            ((view as? TextView)?.text?.toString().orEmpty())
                        ).lowercase()
                    assertFalse("kontrol hentikan: $label", label.contains("hentikan") || label.contains("stop"))
                }
            }
        }
    }

    @Test
    fun blocked_package_offers_no_exception_request_and_explains_it() {
        launch("blocked_package").use { scenario ->
            scenario.onActivity { activity ->
                val requestLabel = activity.getString(R.string.block_request_exception)
                val requestDescription = activity.getString(R.string.block_request_exception_description)
                val expectedMessage = BlockActivity.messageFor("blocked_package", LanguageStore.current(activity))
                var foundMessage = false
                walk(activity.window.decorView) { view ->
                    if (!view.isShown) return@walk
                    val label = view.contentDescription?.toString().orEmpty()
                    val text = (view as? TextView)?.text?.toString().orEmpty()
                    assertFalse(
                        "kontrol minta pengecualian tidak boleh tampil untuk blokir total",
                        label == requestDescription || text == requestLabel || text == activity.getString(R.string.block_request_sent),
                    )
                    if (text == expectedMessage) foundMessage = true
                }
                assertTrue("alasan blokir total harus terbaca", foundMessage)
            }
        }
    }

    @Test
    fun time_limit_and_downtime_still_offer_exception_request() {
        for (reason in listOf("time_limit_exceeded", "downtime")) {
            launch(reason).use { scenario ->
                scenario.onActivity { activity ->
                    val requestLabel = activity.getString(R.string.block_request_exception)
                    var found: TextView? = null
                    walk(activity.window.decorView) { view ->
                        if (view is TextView && view.text.toString() == requestLabel) found = view
                    }
                    assertNotNull("tombol minta pengecualian harus ada untuk $reason", found)
                    assertTrue("tombol minta pengecualian harus dapat diklik untuk $reason", found!!.isClickable)
                }
            }
        }
    }

    @Test
    fun block_screen_uses_its_own_task() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getActivityInfo(
            ComponentName(context, BlockActivity::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(
            "layar blokir harus memakai task terpisah",
            info.taskAffinity == "org.openparentalguard.agent.BLOCK",
        )
        assertTrue(
            "layar blokir harus noHistory",
            info.flags and ActivityInfo.FLAG_NO_HISTORY != 0,
        )
        assertTrue(
            "layar blokir harus keluar dari recents",
            info.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0,
        )
    }

    @Test
    fun back_sends_home_and_finishes_the_screen() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val monitor = Instrumentation.ActivityMonitor(
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) },
            null,
            false,
        )
        instrumentation.addMonitor(monitor)
        val scenario = launch()
        var activity: BlockActivity? = null
        try {
            scenario.onActivity {
                activity = it
                it.onBackPressedDispatcher.onBackPressed()
            }
            val deadline = System.currentTimeMillis() + 2000
            while (monitor.hits == 0 && System.currentTimeMillis() < deadline) {
                Thread.sleep(25)
            }
            instrumentation.waitForIdleSync()
            assertTrue("tombol Back harus membuka HOME", monitor.hits > 0)
            val finishDeadline = System.currentTimeMillis() + 2000
            while (activity?.isFinishing != true && activity?.isDestroyed != true &&
                System.currentTimeMillis() < finishDeadline
            ) {
                Thread.sleep(25)
            }
            assertTrue(
                "layar blokir harus selesai setelah kembali",
                activity!!.isFinishing || activity!!.isDestroyed || scenario.state != Lifecycle.State.RESUMED,
            )
        } finally {
            scenario.close()
            instrumentation.removeMonitor(monitor)
        }
    }
}
