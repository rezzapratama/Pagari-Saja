package org.openparentalguard.agent.report

/**
 * Kode galat terakhir untuk diagnostik. Hanya nama kelas galat dan waktu,
 * tanpa isi pesan, host, atau token.
 */
object LastErrorStore {
    @Volatile private var entry: Pair<String, Long>? = null

    fun record(code: String) {
        entry = code to System.currentTimeMillis()
    }

    fun read(): Pair<String, Long>? = entry
}
