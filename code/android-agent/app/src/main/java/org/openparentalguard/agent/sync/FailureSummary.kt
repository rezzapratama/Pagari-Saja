package org.openparentalguard.agent.sync

/**
 * Class name only. Exception messages can carry a request URL with its token
 * (FileNotFoundException, tailnet errors), and logs must not carry them (Prinsip VII).
 */
fun failureSummary(e: Throwable): String = e.javaClass.simpleName
