package org.openparentalguard.agent.sync

import android.content.Context
import org.json.JSONObject
import uniffi.opg_core.AppAction
import uniffi.opg_core.DecisionReason
import uniffi.opg_core.FocusSession
import uniffi.opg_core.focusEffectiveNow
import uniffi.opg_core.focusRemainingMs
import java.time.LocalDateTime

/**
 * Penyimpanan kecil sesi Focus Mode. [FocusPrefs] memisahkan Android dari
 * logika penyimpanan agar dapat diuji di JVM; perhitungan sisa waktu dan
 * pengingat tetap di inti Rust ([FocusSession]).
 */
interface FocusPrefs {
    fun getString(key: String): String?
    fun getLong(key: String): Long
    fun getBoolean(key: String): Boolean
    fun putString(key: String, value: String?)
    fun putLong(key: String, value: Long)
    fun putBoolean(key: String, value: Boolean)
}

object FocusStore {
    private const val KEY_SESSION = "session"
    private const val KEY_STARTED_ELAPSED = "started_elapsed_ms"
    private const val KEY_REMINDER = "reminder_sent"
    private const val KEY_STATUS = "last_status"

    /** Preferensi Android biasa untuk sesi fokus. */
    fun android(context: Context): FocusPrefs {
        val prefs = context.getSharedPreferences("focus", Context.MODE_PRIVATE)
        return object : FocusPrefs {
            override fun getString(key: String): String? = prefs.getString(key, null)
            override fun getLong(key: String): Long = prefs.getLong(key, 0L)
            override fun getBoolean(key: String): Boolean = prefs.getBoolean(key, false)
            override fun putString(key: String, value: String?) {
                prefs.edit().putString(key, value).apply()
            }
            override fun putLong(key: String, value: Long) {
                prefs.edit().putLong(key, value).apply()
            }
            override fun putBoolean(key: String, value: Boolean) {
                prefs.edit().putBoolean(key, value).apply()
            }
        }
    }

    /** Simpan sesi yang baru diterima. Pengingat kembali belum terkirim. */
    fun save(prefs: FocusPrefs, session: FocusSession, elapsedNowMs: Long) {
        val json = JSONObject()
            .put("started_at_ms", session.startedAtMs.toString())
            .put("ends_at_ms", session.endsAtMs.toString())
            .put("duration_ms", session.durationMs.toString())
            .put("blocked_packages", session.blockedPackages.joinToString(","))
        prefs.putString(KEY_SESSION, json.toString())
        prefs.putLong(KEY_STARTED_ELAPSED, elapsedNowMs)
        prefs.putBoolean(KEY_REMINDER, false)
        prefs.putString(KEY_STATUS, "running")
    }

    /** Sesi tersimpan, atau null bila belum ada atau rusak. */
    fun load(prefs: FocusPrefs): FocusSession? {
        val raw = prefs.getString(KEY_SESSION) ?: return null
        val json = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return null
        }
        val started = json.optString("started_at_ms").toULongOrNull() ?: return null
        val ends = json.optString("ends_at_ms").toULongOrNull() ?: return null
        val duration = json.optString("duration_ms").toULongOrNull() ?: return null
        val packages = json.optString("blocked_packages").split(",").filter { it.isNotEmpty() }
        return FocusSession(started, ends, duration, packages)
    }

    /** Jam monoton saat sesi diterima. */
    fun startedElapsedMs(prefs: FocusPrefs): Long = prefs.getLong(KEY_STARTED_ELAPSED)

    fun reminderSent(prefs: FocusPrefs): Boolean = prefs.getBoolean(KEY_REMINDER)

    fun markReminderSent(prefs: FocusPrefs) = prefs.putBoolean(KEY_REMINDER, true)

    fun status(prefs: FocusPrefs): String = prefs.getString(KEY_STATUS) ?: ""

    fun setStatus(prefs: FocusPrefs, status: String) = prefs.putString(KEY_STATUS, status)

    fun clear(prefs: FocusPrefs) {
        prefs.putString(KEY_SESSION, null)
        prefs.putLong(KEY_STARTED_ELAPSED, 0L)
        prefs.putBoolean(KEY_REMINDER, false)
        prefs.putString(KEY_STATUS, "")
    }

    /** Sisa waktu sesi fokus dalam milidetik; nol bila tidak ada sesi atau sudah habis. */
    fun remainingMs(prefs: FocusPrefs, wallNowMs: ULong, elapsedNowMs: ULong): Long {
        val session = load(prefs) ?: return 0L
        val startedElapsed = startedElapsedMs(prefs).toULong()
        val effectiveNow = focusEffectiveNow(session, wallNowMs, startedElapsed, elapsedNowMs)
        return focusRemainingMs(session, effectiveNow, startedElapsed, elapsedNowMs).toLong()
    }

    /** Apakah kebijakan fokus masih menutup paket ini menurut mesin kebijakan bersama. */
    fun focusBlocksPackage(
        prefs: FocusPrefs,
        packageName: String,
        wallNowMs: ULong,
        elapsedNowMs: ULong,
        localNow: LocalDateTime,
    ): Boolean {
        val engine = RulesStore.policy ?: return false
        val session = load(prefs) ?: return false
        val startedElapsed = startedElapsedMs(prefs).toULong()
        val effectiveNow = focusEffectiveNow(session, wallNowMs, startedElapsed, elapsedNowMs)
        val decision = engine.decideAppAt(
            packageName,
            0uL,
            (localNow.hour * 60 + localNow.minute).toUInt(),
            weekdayOf(localNow.dayOfWeek),
            elapsedNowMs,
            effectiveNow,
        )
        return decision.action == AppAction.CLOSE && decision.reason == DecisionReason.FOCUS
    }
}
