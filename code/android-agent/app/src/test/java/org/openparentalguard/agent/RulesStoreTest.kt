package org.openparentalguard.agent

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.openparentalguard.agent.sync.FocusPrefs
import org.openparentalguard.agent.sync.FocusStore
import org.openparentalguard.agent.sync.RulesStore
import uniffi.opg_core.FocusSession
import java.time.LocalDateTime

/** The store keeps one engine: new rules replace old ones atomically, bad ones never do. */
class RulesStoreTest {

    @Before
    fun reset() {
        NativePolicy.engine("""{"keywords":[]}""") // sets jna.library.path before RulesStore loads the library
        RulesStore.clear()
        RulesStore.rulesLoaded = false
    }

    @After
    fun cleanup() {
        RulesStore.clear()
        RulesStore.rulesLoaded = false
    }

    @Test
    fun newRulesApplyWithoutRestart() {
        assertTrue(RulesStore.replace("""{"keywords":["judi"],"capabilities":{"keywords":true}}"""))
        RulesStore.rulesLoaded = true
        assertEquals(setOf("judi"), RulesStore.keywords)
        assertTrue(RulesStore.replace("""{"keywords":["slot"],"capabilities":{"keywords":true}}"""))
        assertEquals(setOf("slot"), RulesStore.keywords)
    }

    @Test
    fun corruptPayloadKeepsTheLastGoodRules() {
        assertTrue(RulesStore.replace("""{"keywords":["judi"],"capabilities":{"keywords":true}}"""))
        RulesStore.rulesLoaded = true
        assertFalse(RulesStore.replace("""{"time_limits":{"a":-1}}"""))
        assertEquals(setOf("judi"), RulesStore.keywords)
    }

    @Test
    fun legacyCacheWithoutNewFieldsStillLoads() {
        assertTrue(
            RulesStore.replace(
                """{"blocked_packages":["com.game"],"time_limits":{"com.chat":30},"blocked_domains":["example.com"],"keywords":["judi"],"call_rules":{"blocked":[],"allowed":[],"allowed_only":false},"capabilities":{"location":true,"comms":false,"keywords":true}}""",
            ),
        )
        assertEquals(setOf("com.game"), RulesStore.blockedPackages)
        assertEquals(30, RulesStore.timeLimits["com.chat"])
        assertEquals(setOf("example.com"), RulesStore.blockedDomains)
        assertEquals(setOf("judi"), RulesStore.keywords)
        assertTrue(RulesStore.capabilities.location)
        assertTrue(RulesStore.rules()?.downtime?.isEmpty() == true)
        assertEquals(emptySet<String>(), RulesStore.exceptedDomains)
    }

    @Test
    fun exceptedDomainsWinOverEveryBlockSource() {
        assertTrue(
            RulesStore.replace(
                """{"blocked_domains":["contoh.com","iklan.example"],"domain_categories":{"contoh.com":"adult"},"excepted_domains":["contoh.com"]}""",
            ),
        )
        RulesStore.rulesLoaded = true
        assertEquals(setOf("contoh.com"), RulesStore.exceptedDomains)
        val engine = RulesStore.policy!!
        val excepted = engine.checkDomain("sub.contoh.com")
        assertFalse(excepted.blocked)
        assertEquals("exception", excepted.category)
        // Jalur aksesibilitas dan jalur filter web memberi hasil sama.
        assertEquals(excepted.blocked, engine.checkDomainWithList("sub.contoh.com", true).blocked)
        assertTrue(engine.checkDomain("iklan.example").blocked)
        // Fail-closed saat daftar tidak tersedia.
        assertTrue(engine.checkDomainWithList("contoh.com", false).blocked)
    }

    @Test
    fun staleExpectedVersionIsRejected() {
        assertTrue(RulesStore.replace("""{"keywords":["judi"],"capabilities":{"keywords":true}}""", 0uL))
        assertEquals(1uL, RulesStore.rulesVersion)
        assertFalse(RulesStore.replace("""{"keywords":["slot"],"capabilities":{"keywords":true}}""", 0uL))
        assertEquals(setOf("judi"), RulesStore.keywords)
        assertEquals(1uL, RulesStore.rulesVersion)
        assertTrue(RulesStore.replace("""{"keywords":["slot"],"capabilities":{"keywords":true}}""", 1uL))
        assertEquals(2uL, RulesStore.rulesVersion)
        assertEquals(setOf("slot"), RulesStore.keywords)
    }

    @Test
    fun clearResetsTheVersion() {
        assertTrue(RulesStore.replace("""{"keywords":["judi"],"capabilities":{"keywords":true}}""", 0uL))
        assertEquals(1uL, RulesStore.rulesVersion)
        RulesStore.clear()
        assertEquals(0uL, RulesStore.rulesVersion)
    }

    @Test
    fun clearEmptiesTheRules() {
        assertTrue(RulesStore.replace("""{"keywords":["judi"]}"""))
        RulesStore.clear()
        assertTrue(RulesStore.keywords.isEmpty())
        assertEquals(emptySet<String>(), RulesStore.blockedPackages)
    }

    @Test
    fun focusStopsBlockingWhenPackageBecomesAlwaysAllowed() {
        val values = mutableMapOf<String, Any>()
        val prefs = object : FocusPrefs {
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
        val session = FocusSession(1_000_000uL, 1_600_000uL, 600_000uL, listOf("com.game"))
        FocusStore.save(prefs, session, elapsedNowMs = 0)
        val focusJson = """"focus":{"started_at_ms":1000000,"ends_at_ms":1600000,"duration_ms":600000,"blocked_packages":["com.game"]}"""
        val now = LocalDateTime.of(2026, 1, 1, 12, 0)
        val wallNow = 1_300_000uL
        val elapsedNow = 300_000uL

        assertTrue(RulesStore.replace("{$focusJson}"))
        assertTrue(FocusStore.focusBlocksPackage(prefs, "com.game", wallNow, elapsedNow, now))

        assertTrue(RulesStore.replace("{$focusJson,\"always_allowed\":[\"com.game\"]}"))
        assertFalse(FocusStore.focusBlocksPackage(prefs, "com.game", wallNow, elapsedNow, now))
    }
}
