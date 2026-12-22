package org.openparentalguard.agent.sync

/**
 * Host jarak jauh harus otoritas URL polos: tanpa skema, path, userinfo,
 * backslash, atau spasi. IPv6 ditulis dalam kurung siku.
 */
internal fun remoteHostValid(host: String): Boolean =
    host.isNotBlank() && host.none { it == '/' || it == '@' || it == '\\' || it.isWhitespace() }
