package org.openparentalguard.agent.remote

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import org.openparentalguard.agent.R
import org.openparentalguard.agent.ui.LanguageStore

/**
 * Shows the child that a remote camera session is running, and which camera.
 * Short-lived: shown while one still is captured, then removed.
 */
object RemoteSessionNotice {
    private const val CHANNEL_ID = "remote_session"
    private const val NOTIFICATION_ID = 2
    private const val TAG = "RemoteSessionNotice"

    /** Hasil menampilkan pemberitahuan. Selain SHOWN, sesi tidak boleh mengambil media. */
    enum class Outcome { SHOWN, APP_OFF, CHANNEL_OFF }

    /** Returns a non-SHOWN outcome when the child cannot see a notice, so the caller must not capture. */
    fun show(context: Context, kind: String): Outcome {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) {
            Log.w(TAG, "Notifications disabled; refusing to run a hidden session")
            return Outcome.APP_OFF
        }
        val strings = LanguageStore.wrap(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, strings.getString(R.string.remote_session_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        // Pengguna bisa memblokir channel; areNotificationsEnabled() tetap true.
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
            Log.w(TAG, "Remote session channel blocked; refusing to run a hidden session")
            return Outcome.CHANNEL_OFF
        }
        val camera = strings.getString(
            when (kind) {
                "camera_front" -> R.string.camera_front
                "camera_back" -> R.string.camera_back
                "microphone" -> R.string.camera_microphone
                else -> R.string.camera_screen
            },
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setContentTitle(strings.getString(R.string.remote_session_title))
            .setContentText(strings.getString(R.string.remote_session_text, camera))
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
            return Outcome.SHOWN
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission missing", e)
            return Outcome.APP_OFF
        }
    }

    fun hide(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}
