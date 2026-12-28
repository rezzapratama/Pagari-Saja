package org.openparentalguard.agent.ui

import org.openparentalguard.agent.R

/** State optimistic UI untuk aksi utama. */
enum class OptimisticState {
    IDLE, PENDING, CONFIRMED, FAILED, ROLLED_BACK
}

/** Hasil penanganan conflict antara nilai lokal dan masuk. */
enum class ConflictResolution {
    LATEST_WINS, ASK_USER
}

/**
 * Helper optimistic UI: transisi state IDLE → PENDING → CONFIRMED/FAILED → ROLLED_BACK → IDLE.
 * Respons visual harus tampil maksimal 100 ms setelah [begin] dipanggil.
 */
object PagariOptimistic {
    private var state = OptimisticState.IDLE
    private var onConfirmed: (() -> Unit)? = null
    private var onRollback: (() -> Unit)? = null
    private var errorMessage: String? = null

    fun currentState(): OptimisticState = state

    /** Mulai optimistic: eksekusi [immediateAction] segera (visual respons ≤ 100 ms). */
    fun begin(
        immediateAction: () -> Unit,
        onConfirmed: (() -> Unit)? = null,
        onRollback: (() -> Unit)? = null,
    ) {
        state = OptimisticState.PENDING
        this.onConfirmed = onConfirmed
        this.onRollback = onRollback
        errorMessage = null
        immediateAction()
    }

    /** Konfirmasi sukses: state → CONFIRMED lalu IDLE. */
    fun confirm() {
        if (state != OptimisticState.PENDING) return
        state = OptimisticState.CONFIRMED
        onConfirmed?.invoke()
        clear()
    }

    /** Gagal: state → FAILED → ROLLED_BACK → IDLE, jalankan rollback, simpan pesan kesalahan. */
    fun fail(message: String) {
        if (state != OptimisticState.PENDING) return
        state = OptimisticState.FAILED
        errorMessage = message
        val rollback = onRollback
        onConfirmed = null
        onRollback = null
        rollback?.invoke()
        state = OptimisticState.ROLLED_BACK
        state = OptimisticState.IDLE
    }

    fun getErrorMessage(): String? = errorMessage

    fun reset() {
        clear()
    }

    /** ConflictHandler: bandingkan nilai lokal dan masuk. Pilih LATEST_WINS atau ASK_USER. */
    fun handleConflict(localValue: Any, incomingValue: Any): ConflictResolution {
        if (localValue == incomingValue) return ConflictResolution.LATEST_WINS
        return if (state == OptimisticState.PENDING) {
            ConflictResolution.ASK_USER
        } else {
            ConflictResolution.LATEST_WINS
        }
    }

    private fun clear() {
        state = OptimisticState.IDLE
        onConfirmed = null
        onRollback = null
        errorMessage = null
    }
}

/**
 * Tampilkan dialog pilihan data saat conflict meminta konfirmasi.
 * [onChoose] menerima true untuk memakai data terbaru, false untuk mempertahankan data lokal.
 */
fun showConflictDialog(
    context: android.content.Context,
    localLabel: String,
    incomingLabel: String,
    onChoose: (Boolean) -> Unit,
) {
    android.app.AlertDialog.Builder(context)
        .setTitle(R.string.conflict_dialog_title)
        .setMessage(R.string.conflict_dialog_message)
        .setPositiveButton(incomingLabel) { _, _ -> onChoose(true) }
        .setNegativeButton(localLabel) { _, _ -> onChoose(false) }
        .setCancelable(false)
        .show()
}
