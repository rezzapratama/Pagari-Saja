package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageStoreTest {
    @Test
    fun storedChoiceWins() {
        assertEquals("ms-MY", LanguageStore.resolve("ms-MY", "en-US"))
    }

    @Test
    fun systemTagUsedWhenNoChoice() {
        assertEquals("en", LanguageStore.resolve(null, "en-US"))
        assertEquals("ms-MY", LanguageStore.resolve(null, "ms"))
        assertEquals("id", LanguageStore.resolve(null, "in-ID"))
    }

    @Test
    fun unsupportedSystemFallsBackToIndonesian() {
        assertEquals("id", LanguageStore.resolve(null, "ja-JP"))
    }

    @Test
    fun invalidStoredValueIsIgnored() {
        assertEquals("en", LanguageStore.resolve("xx", "en-US"))
        assertEquals("id", LanguageStore.resolve("", null))
    }
}
