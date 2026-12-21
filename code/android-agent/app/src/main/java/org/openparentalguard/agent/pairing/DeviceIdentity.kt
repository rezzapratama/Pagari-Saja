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
    private const val KEY_SECRET = "identity_secret"

    // shortcut: kunci disimpan di SharedPreferences biasa seperti token.
    // Naikkan ke Android Keystore saat grant perlu tanda tangan perangkat.
    fun childId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val public = prefs.getString(KEY_PUBLIC, null) ?: run {
            val keypair = generateKeypair()
            val hex = TlsPinning.hex(keypair.public)
            prefs.edit()
                .putString(KEY_PUBLIC, hex)
                .putString(KEY_SECRET, TlsPinning.hex(keypair.secret))
                .apply()
            hex
        }
        return childIdForToken(public)
    }
}
