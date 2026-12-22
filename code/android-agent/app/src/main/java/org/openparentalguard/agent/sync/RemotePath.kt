package org.openparentalguard.agent.sync

/** Konfigurasi lengkap untuk mengulang sinkronisasi lewat jalur jarak jauh. */
internal data class RemoteRetryTarget(val host: String, val token: String, val port: Int, val pin: String)

/**
 * Retry jalur jarak jauh hanya layak setelah LAN gagal dan semua konfigurasi
 * serta node siap. Murni agar dapat diuji tanpa Android.
 */
internal fun remoteRetryTarget(
    lanOk: Boolean?,
    nodeUp: Boolean,
    host: String?,
    token: String?,
    port: Int?,
    certPin: String?,
): RemoteRetryTarget? =
    if (lanOk == false && nodeUp && host != null && remoteHostValid(host) &&
        token != null && port != null && certPin != null
    ) {
        RemoteRetryTarget(host, token, port, certPin)
    } else {
        null
    }
