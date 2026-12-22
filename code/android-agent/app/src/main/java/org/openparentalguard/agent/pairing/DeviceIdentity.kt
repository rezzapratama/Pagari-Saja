package org.openparentalguard.agent.pairing

import android.content.Context
import uniffi.opg_core.childIdForToken
import uniffi.opg_core.generateKeypair

/**
 * Identitas perangkat anak yang stabil:
 * `child_id` = fingerprint kunci publik perangkat, bukan hash token pairing.
 * Pairing ulang tidak mengubah identitas selama kunci tersimpan.
 */
object DeviceIdentity {
    private const val PREFS = "pairing"
    private const val KEY_PUBLIC = "identity_public"
    private const val LEGACY_SECRET = "identity_secret"

    // Kunci privat tidak dipakai (child_id hanya dari kunci publik), jadi
    // tidak disimpan. Nilai lama dari versi sebelumnya dibuang.
    @Synchronized
    fun childId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.contains(LEGACY_SECRET)) {
            prefs.edit().remove(LEGACY_SECRET).apply()
        }
        val public = prefs.getString(KEY_PUBLIC, null) ?: run {
            val hex = TlsPinning.hex(generateKeypair().public)
            prefs.edit().putString(KEY_PUBLIC, hex).apply()
            hex
        }
        return childIdForToken(public)
    }
}
