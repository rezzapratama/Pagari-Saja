package org.openparentalguard.agent.sync

import android.content.Context
import org.openparentalguard.agent.R
import org.openparentalguard.agent.ui.LanguageStore

// Call/SMS/contacts ride on every 10th push (~5 min): the contact list is too big
// to resend every 30 s. The dashboard merges, so resending is harmless.
private const val COMMS_EVERY_N_PUSHES = 10

/**
 * sec2: the one place that decides what may leave the phone. Location, the call/SMS
 * log and keyword alerts are collected only while the parent has them turned on, and
 * the notice the child always sees lists exactly those.
 */
object Consent {
    enum class Seen { APP_USE, LOCATION, COMMS, KEYWORDS, WEB, NOTIFICATIONS }

    fun keywords(rules: Set<String>, caps: Capabilities): Set<String> = if (caps.keywords) rules else emptySet()

    fun location(fix: LocationFix?, caps: Capabilities): LocationFix? = if (caps.location) fix else null

    fun commsDue(pushes: Int, caps: Capabilities): Boolean = caps.comms && pushes % COMMS_EVERY_N_PUSHES == 0

    /** What the parent can currently see, in display order. */
    fun seen(caps: Capabilities): List<Seen> = buildList {
        add(Seen.APP_USE)
        if (caps.location) add(Seen.LOCATION)
        if (caps.comms) add(Seen.COMMS)
        if (caps.keywords) add(Seen.KEYWORDS)
        if (caps.web) add(Seen.WEB)
        if (caps.notifications) add(Seen.NOTIFICATIONS)
    }

    /** The persistent notification's text: what the parent can see right now. */
    fun notice(context: Context, caps: Capabilities): String {
        val strings = LanguageStore.wrap(context)
        val labels = seen(caps).map { seen ->
            strings.getString(
                when (seen) {
                    Seen.APP_USE -> R.string.consent_seen_app_use
                    Seen.LOCATION -> R.string.consent_seen_location
                    Seen.COMMS -> R.string.consent_seen_comms
                    Seen.KEYWORDS -> R.string.consent_seen_keywords
                    Seen.WEB -> R.string.consent_seen_web
                    Seen.NOTIFICATIONS -> R.string.consent_seen_notifications
                },
            )
        }
        return strings.getString(R.string.consent_notice, labels.joinToString(", "))
    }
}
