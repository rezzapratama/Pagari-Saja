package org.openparentalguard.agent.permission

import android.content.Context
import android.util.Log
import java.util.UUID
import org.openparentalguard.agent.sync.RulesStore
import uniffi.opg_core.RecordInput
import uniffi.opg_core.RecordKind

/** Snapshot kesehatan izin disimpan di penyimpanan lokal terenkripsi. */
object PermissionHealthStore {
    private const val TAG = "PermissionHealthStore"
    private const val DEVICE_ID = "android"
    private const val QUERY_LIMIT = 200u

    fun save(context: Context, json: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val storage = RulesStore.sharedStorage(context) ?: return false
        val id = "permission_${nowMs}_${UUID.randomUUID().toString().take(8)}"
        return try {
            storage.append(
                RecordInput(id, RecordKind.PERMISSION_HEALTH, DEVICE_ID, nowMs.toULong(), json),
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Cannot store permission health", e)
            false
        }
    }

    /** Snapshot terbaru, atau null bila belum ada. */
    fun latest(context: Context): String? {
        val storage = RulesStore.sharedStorage(context) ?: return null
        return try {
            storage.query(RecordKind.PERMISSION_HEALTH, 0u, ULong.MAX_VALUE, QUERY_LIMIT, 0u)
                .maxByOrNull { it.occurredAtMs }
                ?.payloadJson
        } catch (e: Exception) {
            Log.w(TAG, "Cannot read permission health", e)
            null
        }
    }

    fun deleteAll(context: Context): Int {
        val storage = RulesStore.sharedStorage(context) ?: return 0
        val records = try {
            storage.query(RecordKind.PERMISSION_HEALTH, 0u, ULong.MAX_VALUE, QUERY_LIMIT, 0u)
        } catch (e: Exception) {
            return 0
        }
        var removed = 0
        for (record in records) {
            if (storage.delete(record.id)) removed++
        }
        return removed
    }
}
