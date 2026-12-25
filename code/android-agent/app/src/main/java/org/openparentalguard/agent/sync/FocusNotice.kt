package org.openparentalguard.agent.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import android.text.format.DateUtils
import org.openparentalguard.agent.R
import org.openparentalguard.agent.ui.BlockActivity
import org.openparentalguard.agent.ui.LanguageStore
import uniffi.opg_core.focusRemainingMs
import uniffi.opg_core.focusReminderDue

/**
 * Notifikasi sesi Focus Mode: sisa waktu tetap dan satu pengingat lima menit.
 * Sisa waktu dan keputusan pengingat dihitung inti Rust ([FocusSession]).
 */
object FocusNotice {
    private const val CHANNEL_ID = "focus_session"
    private const val ONGOING_ID = 3
    private const val REMINDER_ID = 4

    fun update(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val prefs = FocusStore.android(context)
        val session = FocusStore.load(prefs)
        if (session == null) {
            manager.cancel(ONGOING_ID)
            manager.cancel(REMINDER_ID)
            BlockActivity.dismissActiveFocus()
            return
        }
        val nowMs = System.currentTimeMillis().toULong()
        val elapsedMs = SystemClock.elapsedRealtime().toULong()
        val startedElapsed = FocusStore.startedElapsedMs(prefs).toULong()
        val remaining = focusRemainingMs(session, nowMs, startedElapsed, elapsedMs)
        if (remaining == 0uL) {
            FocusStore.setStatus(prefs, "finished")
            manager.cancel(ONGOING_ID)
            BlockActivity.dismissActiveFocus()
            return
        }
        if (!manager.areNotificationsEnabled()) return
        val strings = LanguageStore.wrap(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, strings.getString(R.string.focus_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val remainingText = DateUtils.formatElapsedTime(remaining.toLong() / 1000)
        val ongoing = Notification.Builder(context, CHANNEL_ID)
            .setContentTitle(strings.getString(R.string.focus_notice_title))
            .setContentText(strings.getString(R.string.focus_notice_text, remainingText))
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .build()
        manager.notify(ONGOING_ID, ongoing)
        if (focusReminderDue(session, nowMs, startedElapsed, elapsedMs, FocusStore.reminderSent(prefs))) {
            val reminder = Notification.Builder(context, CHANNEL_ID)
                .setContentTitle(strings.getString(R.string.focus_reminder_title))
                .setContentText(strings.getString(R.string.focus_reminder_text))
                .setSmallIcon(R.drawable.ic_notification)
                .build()
            manager.notify(REMINDER_ID, reminder)
            FocusStore.markReminderSent(prefs)
        }
    }
}
