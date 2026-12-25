package org.openparentalguard.agent

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class UiCopyHygieneTest {
    private val main: File by lazy {
        listOf(File("src/main"), File("app/src/main")).firstOrNull { it.isDirectory }
            ?: error("src/main not found from ${File(".").absolutePath}")
    }

    private fun sourceText(): String = main.walkTopDown()
        .filter { it.isFile && it.extension in setOf("kt", "xml") }
        .joinToString("\n") { it.readText() }

    @Test
    fun userFacingSourcesDoNotUseLegacyBrand() {
        assertTrue(
            "nama lama Parental Guard masih ada di sumber UI",
            !sourceText().contains("Parental Guard"),
        )
    }

    @Test
    fun dialogsUseLocalizedAppCancelString() {
        assertTrue(
            "dialog masih memakai android.R.string.cancel",
            !sourceText().contains("android.R.string.cancel"),
        )
    }

    @Test
    fun diagnosticsDoNotHardcodeRawEnglishStatusValues() {
        val text = sourceText()
        assertTrue("diagnostik masih memformat accessibility= mentah", !text.contains("\"accessibility=\""))
        assertTrue("diagnostik masih memformat notification= mentah", !text.contains("\"notification=\""))
    }
}
