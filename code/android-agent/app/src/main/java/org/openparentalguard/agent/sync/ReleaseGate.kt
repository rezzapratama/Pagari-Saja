package org.openparentalguard.agent.sync

/**
 * Satu aturan: data anak dihapus hanya setelah dashboard mengonfirmasi laporan
 * pelepasan. Tanpa konfirmasi, data tetap utuh dan sinkronisasi mencoba lagi.
 */
internal object ReleaseGate {
    fun mayWipe(confirmed: Boolean): Boolean = confirmed
}
