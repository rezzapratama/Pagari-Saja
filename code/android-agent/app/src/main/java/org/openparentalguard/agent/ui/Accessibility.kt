package org.openparentalguard.agent.ui

/** Joins the parts TalkBack should read for one row, without doubled punctuation. */
fun rowDescription(title: String, summary: String? = null, status: String? = null): String =
    listOfNotNull(title, summary, status)
        .map { it.trim().removeSuffix(".") }
        .filter { it.isNotEmpty() }
        .joinToString(". ")

/** Keeps a live region from repeating the same announcement. */
class AnnouncementGate {
    private var last: String? = null

    fun take(next: String?): String? {
        if (next == null || next == last) return null
        last = next
        return next
    }
}
