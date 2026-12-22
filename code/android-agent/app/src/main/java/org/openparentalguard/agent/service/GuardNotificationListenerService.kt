package org.openparentalguard.agent.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.openparentalguard.agent.sync.NotificationContentStore
import org.openparentalguard.agent.sync.NotificationMetaStore
import org.openparentalguard.agent.sync.RulesStore

/**
 * Counts notifications per app while the parent has notifications on.
 * It reads the package name and whether the notification is silent. It reads
 * the title and text only when the parent turned message-content consent on.
 */
class GuardNotificationListenerService : NotificationListenerService() {
    // Callback ini di main thread; tulis disk/enkripsi harus pindah thread.
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor { task ->
        Thread(task, "notification-store").apply { isDaemon = true }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg == packageName) return
        val now = System.currentTimeMillis()
        val notifications = RulesStore.capabilities.notifications
        val consent = RulesStore.messageContentConsent
        if (!notifications && !consent) return
        val silent = isSilent(sbn.notification)
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val context = applicationContext
        worker.execute {
            if (notifications) NotificationMetaStore.record(context, pkg, silent, now)
            if (consent) NotificationContentStore.capture(context, pkg, title, text, now)
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private fun isSilent(n: Notification): Boolean =
        n.sound == null && n.vibrate == null && (n.defaults and Notification.DEFAULT_SOUND) == 0
}
