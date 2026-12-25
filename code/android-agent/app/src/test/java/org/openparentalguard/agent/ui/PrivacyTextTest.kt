package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyTextTest {
    @Test
    fun privacy_blocks_drop_markdown_markers_and_keep_sections() {
        val blocks = privacyBlocks(
            """
            # Kebijakan Privasi

            **Versi:** 1
            ## 1. Data yang diproses
            Aplikasi memproses **data** lokal.
            - Kode: example
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                PrivacyBlock(PrivacyBlockKind.BODY, "Versi: 1"),
                PrivacyBlock(PrivacyBlockKind.SECTION, "1. Data yang diproses"),
                PrivacyBlock(PrivacyBlockKind.BODY, "Aplikasi memproses data lokal."),
                PrivacyBlock(PrivacyBlockKind.BODY, "- Kode: example"),
            ),
            blocks,
        )
        val joined = blocks.joinToString("\n") { it.text }
        assertFalse(joined.contains("**"))
        assertFalse(joined.contains("##"))
        assertTrue(blocks.first { it.kind == PrivacyBlockKind.SECTION }.text.startsWith("1. "))
    }
}
