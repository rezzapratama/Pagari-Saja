package org.openparentalguard.agent.sync

import android.content.Context
import android.util.Base64
import android.util.Log
import java.util.UUID
import org.json.JSONObject
import uniffi.opg_core.RecordInput
import uniffi.opg_core.RecordKind

/**
 * Bukti tangkapan layar obrolan AI, disimpan lokal dan terenkripsi oleh
 * `opg-core` Storage.
 *
 * Hanya dibuat saat consent orang tua aktif. Bukti dihapus setelah 30 hari,
 * saat perangkat dilepas, atau lewat [deleteAll].
 */
object ChatEvidenceStore {
    private const val TAG = "ChatEvidenceStore"
    private const val DEVICE_ID = "android"
    const val RETENTION_MS = 30L * 24 * 60 * 60 * 1000
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_ENTRIES = 200
    private const val MAX_TOTAL_BYTES = 16L * 1024 * 1024
    private const val QUERY_LIMIT = 1000u

    /**
     * Menyimpan satu JPEG bila consent aktif. Mengembalikan id record, atau
     * null bila ditolak. Tidak ada tangkapan tanpa consent.
     */
    fun capture(context: Context, app: String, keyword: String, jpeg: ByteArray, nowMs: Long = System.currentTimeMillis()): String? {
        if (!RulesStore.chatEvidenceConsent) return null
        if (jpeg.isEmpty() || jpeg.size > MAX_BYTES) return null
        val storage = RulesStore.sharedStorage(context) ?: return null
        val id = "chat_${nowMs}_${UUID.randomUUID().toString().take(8)}"
        val payload = JSONObject()
            .put("app", app)
            .put("keyword", keyword)
            .put("mime", "image/jpeg")
            .put("bytes", jpeg.size)
            .put("image", Base64.encodeToString(jpeg, Base64.NO_WRAP))
        return try {
            storage.append(RecordInput(id, RecordKind.CHAT_EVIDENCE, DEVICE_ID, nowMs.toULong(), payload.toString()))
            prune(context, nowMs)
            id
        } catch (e: Exception) {
            Log.w(TAG, "Cannot store chat evidence: ${failureSummary(e)}")
            null
        }
    }

    /**
     * Menghapus bukti yang lebih tua dari 30 hari atau di luar batas jumlah/ukuran
     * total; mengembalikan jumlahnya. Bukti terbaru dipertahankan.
     */
    fun prune(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val storage = RulesStore.sharedStorage(context) ?: return 0
        // Simpan metadata saja, bukan seluruh payload, saat memindai semua halaman.
        val found = ArrayList<Triple<String, ULong, Int>>()
        try {
            var offset = 0u
            while (true) {
                val page = storage.query(RecordKind.CHAT_EVIDENCE, 0u, ULong.MAX_VALUE, QUERY_LIMIT, offset)
                if (page.isEmpty()) break
                for (record in page) {
                    found += Triple(record.id, record.occurredAtMs, record.payloadJson.length)
                }
                if (page.size < QUERY_LIMIT.toInt()) break
                offset += QUERY_LIMIT
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cannot read chat evidence: ${failureSummary(e)}")
            return 0
        }
        var kept = 0
        var keptBytes = 0L
        var removed = 0
        for ((id, at, size) in found.sortedByDescending { it.second }) {
            val tooOld = nowMs - at.toLong() >= RETENTION_MS
            if (tooOld || kept >= MAX_ENTRIES || keptBytes + size > MAX_TOTAL_BYTES) {
                if (storage.delete(id)) removed++
            } else {
                kept++
                keptBytes += size
            }
        }
        return removed
    }

    /** Menghapus semua bukti obrolan. Dipakai saat perangkat dilepas. */
    fun deleteAll(context: Context): Int {
        val storage = RulesStore.sharedStorage(context) ?: return 0
        val records = try {
            storage.query(RecordKind.CHAT_EVIDENCE, 0u, ULong.MAX_VALUE, QUERY_LIMIT, 0u)
        } catch (e: Exception) {
            return 0
        }
        var removed = 0
        for (record in records) {
            if (storage.delete(record.id)) removed++
        }
        return removed
    }

    /** Menghapus bukti yang diambil sebelum `beforeMs`. Idempoten. */
    fun deleteBefore(context: Context, beforeMs: ULong): Int {
        if (beforeMs == 0uL) return 0
        val storage = RulesStore.sharedStorage(context) ?: return 0
        val records = try {
            storage.query(RecordKind.CHAT_EVIDENCE, 0u, beforeMs, QUERY_LIMIT, 0u)
        } catch (e: Exception) {
            return 0
        }
        var removed = 0
        for (record in records) {
            if (record.occurredAtMs < beforeMs && storage.delete(record.id)) removed++
        }
        return removed
    }
}
