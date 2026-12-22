package org.openparentalguard.agent.permission

import android.content.Context
import android.provider.Settings
import org.json.JSONObject
import uniffi.opg_core.PermissionAlert
import uniffi.opg_core.PermissionChange
import uniffi.opg_core.PermissionStatus
import uniffi.opg_core.buildAlert
import uniffi.opg_core.snapshotJson

/**
 * Menyusun snapshot dan peringatan dari status nyata.
 * Kunci dedupe disimpan agar kondisi yang sama tidak dikirim ulang.
 */
object PermissionMonitor {
    private const val PREFS = "permission_monitor"
    private const val KEY_STATES = "last_states"
    private const val KEY_ALERT = "last_alert"
    private const val KEY_SENT_AT = "last_alert_sent_ms"
    private const val KEY_PENDING = "pending_changes"
    private const val ALERT_WINDOW_MS = 60_000L

    data class Result(val snapshot: String?, val alert: PermissionAlert?)

    @Synchronized
    fun check(context: Context, nowMs: Long = System.currentTimeMillis()): Result {
        val states = PermissionCatalog(AndroidPermissionStatusReader(context)).states()
        val childId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID,
        ) ?: "android"
        val appVersion = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
        val snapshot = snapshotOf(states, childId, appVersion, nowMs.toULong())
        val json = try {
            snapshotJson(snapshot)
        } catch (e: Exception) {
            null
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = try {
            JSONObject(prefs.getString(KEY_STATES, "{}") ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        val changes = states.mapNotNull { state ->
            if (!previous.has(state.capabilityId)) return@mapNotNull null
            val old = try {
                PermissionStatus.valueOf(previous.getString(state.capabilityId))
            } catch (e: Exception) {
                return@mapNotNull null
            }
            if (old == state.status) {
                null
            } else {
                PermissionChange(state.capabilityId, old, state.status)
            }
        }
        if (json != null && (changes.isNotEmpty() || previous.length() == 0)) {
            PermissionHealthStore.save(context, json, nowMs)
        }
        prefs.edit()
            .putString(
                KEY_STATES,
                JSONObject().apply {
                    states.forEach { put(it.capabilityId, it.status.name) }
                }.toString(),
            )
            .apply()
        val pending = readChanges(prefs.getString(KEY_PENDING, "[]") ?: "[]") + changes
        val lastSent = prefs.getLong(KEY_SENT_AT, 0L)
        val maySend = pending.isNotEmpty() && (lastSent == 0L || nowMs - lastSent >= ALERT_WINDOW_MS)
        val alert = if (maySend) buildAlert(childId, pending, nowMs.toULong()) else null
        val fresh = freshAlert(alert, prefs.getString(KEY_ALERT, null))
        prefs.edit()
            .putString(KEY_PENDING, if (maySend) "[]" else writeChanges(pending))
            .apply {
                if (fresh != null) {
                    putString(KEY_ALERT, fresh.dedupeKey)
                    putLong(KEY_SENT_AT, nowMs)
                }
            }
            .apply()
        return Result(json, fresh)
    }

    /** True bila status berbeda dari catatan, tanpa menyimpan apa pun. */
    fun hasChanged(context: Context): Boolean {
        val states = PermissionCatalog(AndroidPermissionStatusReader(context)).states()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = try {
            val json = JSONObject(prefs.getString(KEY_STATES, "{}") ?: "{}")
            json.keys().asSequence().associateWith { PermissionStatus.valueOf(json.getString(it)) }
        } catch (e: Exception) {
            return true
        }
        return statesChanged(previous, states)
    }

    private fun readChanges(json: String): List<PermissionChange> = try {
        val arr = org.json.JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PermissionChange(
                o.getString("capability_id"),
                PermissionStatus.valueOf(o.getString("from")),
                PermissionStatus.valueOf(o.getString("to")),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun writeChanges(changes: List<PermissionChange>): String =
        org.json.JSONArray().apply {
            changes.forEach { c ->
                put(
                    JSONObject()
                        .put("capability_id", c.capabilityId)
                        .put("from", c.from.name)
                        .put("to", c.to.name),
                )
            }
        }.toString()

    /** Kirim hanya bila kuncinya berbeda dari kiriman terakhir. */
    internal fun freshAlert(alert: PermissionAlert?, lastKey: String?): PermissionAlert? =
        alert?.takeIf { it.dedupeKey != lastKey }
}
