package org.openparentalguard.agent.ui

import android.content.Context
import android.os.SystemClock
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R
import org.openparentalguard.agent.sync.FocusStore
import org.openparentalguard.agent.sync.RulesStore
import uniffi.opg_core.FocusSession

@RunWith(AndroidJUnit4::class)
class BlockActivityFocusLifecycleTest {
    private lateinit var context: Context
    private lateinit var prefs: org.openparentalguard.agent.sync.FocusPrefs

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs = FocusStore.android(context)
        FocusStore.clear(prefs)
        RulesStore.clear()
    }

    @After
    fun tearDown() {
        FocusStore.clear(prefs)
        RulesStore.clear()
    }

    private fun saveFocus(remainingMs: Long) {
        val wall = System.currentTimeMillis().toULong()
        val elapsed = SystemClock.elapsedRealtime().toULong()
        val duration = 600_000uL
        val end = if (remainingMs >= 0) wall + remainingMs.toULong() else wall - (-remainingMs).toULong()
        val session = FocusSession(
            wall - 1_000uL,
            end,
            duration,
            listOf("com.example.test"),
        )
        FocusStore.save(prefs, session, elapsed.toLong())
    }

    private fun launch(): ActivityScenario<BlockActivity> =
        ActivityScenario.launch(BlockActivity.intent(context, "focus", "com.example.test"))

    @Test
    fun expired_focus_on_launch_does_not_show_the_screen() {
        saveFocus(-1_000)
        val scenario = try {
            launch()
        } catch (expected: AssertionError) {
            // ActivityScenario menolak aktivitas yang langsung selesai di onCreate.
            return
        }
        try {
            assertTrue(
                "layar fokus kedaluwarsa tidak boleh tetap resumed",
                scenario.state != Lifecycle.State.RESUMED,
            )
        } finally {
            scenario.close()
        }
    }

    @Test
    fun always_allowed_rule_change_closes_active_screen() {
        val wall = System.currentTimeMillis().toULong()
        val elapsed = SystemClock.elapsedRealtime().toULong()
        val start = wall - 1_000uL
        val end = wall + 599_000uL
        val duration = 600_000uL
        FocusStore.save(prefs, FocusSession(start, end, duration, listOf("com.example.test")), elapsed.toLong())
        val focus = """"focus":{"started_at_ms":$start,"ends_at_ms":$end,"duration_ms":$duration,"blocked_packages":["com.example.test"]}"""
        assertTrue(RulesStore.replace("{$focus}"))
        val scenario = launch()
        try {
            var activity: BlockActivity? = null
            scenario.onActivity { activity = it }
            assertTrue(RulesStore.replace("{$focus,\"always_allowed\":[\"com.example.test\"]}"))
            BlockActivity.recheckActiveFocus()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            assertTrue(
                "layar harus menutup saat paket menjadi always_allowed",
                activity!!.isFinishing || activity!!.isDestroyed || scenario.state != Lifecycle.State.RESUMED,
            )
        } finally {
            scenario.close()
        }
    }

    @Test
    fun expiring_focus_closes_within_two_seconds() {
        repeat(10) { attempt ->
            saveFocus(1_500)
            val scenario = launch()
            try {
                var activity: BlockActivity? = null
                scenario.onActivity { activity = it }
                val deadline = SystemClock.elapsedRealtime() + 2_000
                while (SystemClock.elapsedRealtime() < deadline &&
                    !(activity!!.isFinishing || activity!!.isDestroyed)
                ) {
                    Thread.sleep(50)
                }
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                assertTrue(
                    "percobaan ${attempt + 1}: layar fokus harus menutup dalam 2 detik",
                    activity!!.isFinishing || activity!!.isDestroyed || scenario.state != Lifecycle.State.RESUMED,
                )
            } finally {
                scenario.close()
            }
        }
    }

    @Test
    fun countdown_text_updates_before_the_session_expires() {
        saveFocus(4_000)
        launch().use { scenario ->
            var initial = ""
            scenario.onActivity { initial = it.findViewById<TextView>(R.id.block_message).text.toString() }
            val deadline = SystemClock.elapsedRealtime() + 1_800
            var current = initial
            while (SystemClock.elapsedRealtime() < deadline && current == initial) {
                Thread.sleep(50)
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                scenario.onActivity { activity ->
                    current = activity.findViewById<TextView>(R.id.block_message).text.toString()
                    assertFalse("layar belum boleh selesai saat sisa waktu masih positif", activity.isFinishing)
                }
            }
            assertNotEquals("teks sisa waktu harus berubah tiap detik", initial, current)
        }
    }

    @Test
    fun active_focus_keeps_the_screen() {
        saveFocus(60_000)
        launch().use { scenario ->
            scenario.onActivity { activity ->
                assertFalse("layar blokir aktif tidak boleh selesai", activity.isFinishing)
            }
        }
    }

    @Test
    fun expired_focus_closes_when_checked() {
        saveFocus(60_000)
        launch().use { scenario ->
            scenario.onActivity { activity ->
                saveFocus(-1_000)
                activity.recheckFocus()
                assertTrue("layar blokir kedaluwarsa harus menutup", activity.isFinishing)
            }
        }
    }

    @Test
    fun removed_session_closes_the_active_screen() {
        saveFocus(60_000)
        val scenario = launch()
        var activity: BlockActivity? = null
        scenario.onActivity { activity = it }
        FocusStore.clear(prefs)
        BlockActivity.dismissActiveFocus()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        assertTrue("layar blokir harus menutup saat fokus hilang", activity!!.isFinishing)
        scenario.close()
    }
}
