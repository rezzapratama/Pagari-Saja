package org.openparentalguard.agent.ui

enum class PrivacyBlockKind { SECTION, BODY }

data class PrivacyBlock(val kind: PrivacyBlockKind, val text: String)

/** Turns the bundled privacy Markdown into plain blocks the dialog can style natively. */
fun privacyBlocks(raw: String): List<PrivacyBlock> = raw.lineSequence().mapNotNull { line ->
    val text = line.trim()
    when {
        text.isEmpty() || text.startsWith("# ") -> null
        text.startsWith("## ") -> PrivacyBlock(
            PrivacyBlockKind.SECTION,
            text.removePrefix("## ").replace("**", ""),
        )
        else -> PrivacyBlock(PrivacyBlockKind.BODY, text.replace("**", ""))
    }
}.toList()
