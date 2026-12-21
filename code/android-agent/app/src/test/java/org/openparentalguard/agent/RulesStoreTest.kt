package org.openparentalguard.agent

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.openparentalguard.agent.sync.RulesStore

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
}
