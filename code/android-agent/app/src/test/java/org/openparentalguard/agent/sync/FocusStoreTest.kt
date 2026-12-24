package org.openparentalguard.agent.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openparentalguard.agent.NativePolicy
import uniffi.opg_core.FocusSession

class FocusStoreTest {
    private class FakePrefs : FocusPrefs {
        val values = mutableMapOf<String, Any>()
        override fun getString(key: String): String? = values[key] as? String
        override fun getLong(key: String): Long = values[key] as? Long ?: 0L
        override fun getBoolean(key: String): Boolean = values[key] as? Boolean ?: false
        override fun putString(key: String, value: String?) {
            if (value == null) values.remove(key) else values[key] = value
        }
        override fun putLong(key: String, value: Long) {
            values[key] = value
        }
        override fun putBoolean(key: String, value: Boolean) {
            values[key] = value
        }
    }

    private fun session() = FocusSession(
        1_000_000uL,
        1_600_000uL,
        600_000uL,
        listOf("com.game", "com.video"),
    )

    @Test fun `save then load round trips the session`() {
        val prefs = FakePrefs()
        FocusStore.save(prefs, session(), elapsedNowMs = 5_000)
        val loaded = FocusStore.load(prefs)
        assertEquals(session(), loaded)
        assertEquals(5_000L, FocusStore.startedElapsedMs(prefs))
        assertEquals("running", FocusStore.status(prefs))
    }

    @Test fun `reminder flag survives and clears with the session`() {
        val prefs = FakePrefs()
        FocusStore.save(prefs, session(), 0)
        assertFalse(FocusStore.reminderSent(prefs))
        FocusStore.markReminderSent(prefs)
        assertTrue(FocusStore.reminderSent(prefs))
        FocusStore.clear(prefs)
        assertFalse(FocusStore.reminderSent(prefs))
        assertNull(FocusStore.load(prefs))
        assertEquals("", FocusStore.status(prefs))
    }

    @Test fun `a broken stored session reads as none`() {
        val prefs = FakePrefs()
        prefs.putString("session", "{bukan json")
        assertNull(FocusStore.load(prefs))
        prefs.putString("session", """{"started_at_ms":"1","ends_at_ms":"2"}""")
        assertNull(FocusStore.load(prefs))
    }

    @Test fun `an empty package list round trips`() {
        val prefs = FakePrefs()
        val all = FocusSession(10uL, 20uL, 10uL, emptyList())
        FocusStore.save(prefs, all, 0)
        assertEquals(all, FocusStore.load(prefs))
    }

    @Test fun `remaining time follows the active session and drops when gone`() {
        NativePolicy.load()
        val prefs = FakePrefs()
        assertEquals(0L, FocusStore.remainingMs(prefs, 1_300_000uL, 5_000uL))

        FocusStore.save(prefs, session(), 5_000)
        assertEquals(300_000L, FocusStore.remainingMs(prefs, 1_300_000uL, 5_000uL))
        assertEquals(0L, FocusStore.remainingMs(prefs, 1_700_000uL, 5_000uL))

        FocusStore.clear(prefs)
        assertEquals(0L, FocusStore.remainingMs(prefs, 1_300_000uL, 5_000uL))
    }

    @Test fun `remaining time is zero for a broken session`() {
        NativePolicy.load()
        val prefs = FakePrefs()
        prefs.putString("session", "{bukan json")
        assertEquals(0L, FocusStore.remainingMs(prefs, 1_300_000uL, 5_000uL))
    }
}
