package org.openparentalguard.agent.sync

/**
 * Class name only. Secrets never go to logs. Exception messages can carry a request URL with its token
 * (FileNotFoundException, tailnet errors).
 */
fun failureSummary(e: Throwable): String = e.javaClass.simpleName.ifEmpty { e.javaClass.name }
