package org.openparentalguard.agent.report

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import org.openparentalguard.agent.R
import org.openparentalguard.agent.service.AppMonitorAccessibilityService
import org.openparentalguard.agent.service.GuardNotificationListenerService
import org.openparentalguard.agent.sync.RulesStore
import org.openparentalguard.agent.ui.LanguageStore
import uniffi.opg_core.DiagnosticItem
import uniffi.opg_core.DiagnosticKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostik yang boleh masuk laporan. Hanya kunci dari allowlist.
 * Tidak ada nama perangkat, token, domain, isi pesan, atau lokasi.
 */
object Diagnostics {
    fun collect(context: Context): List<DiagnosticItem> = buildList {
        val strings = LanguageStore.wrap(context)
        val packageInfo = strings.packageManager.getPackageInfo(strings.packageName, 0)
        add(DiagnosticItem(DiagnosticKey.APP_VERSION, packageInfo.versionName ?: "?"))
        add(DiagnosticItem(DiagnosticKey.PLATFORM, "Android"))
        add(
            DiagnosticItem(
                DiagnosticKey.OS_VERSION,
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            ),
        )
        add(DiagnosticItem(DiagnosticKey.DEVICE_MODEL, "${Build.MANUFACTURER} ${Build.MODEL}".trim()))
        val on = strings.getString(R.string.diag_on)
        val off = strings.getString(R.string.diag_off)
        add(
            DiagnosticItem(
                DiagnosticKey.SERVICE_STATUS,
                strings.getString(R.string.diag_service_accessibility) + "=" +
                    (if (accessibilityEnabled(strings)) on else off) + "; " +
                    strings.getString(R.string.diag_service_notifications) + "=" +
                    (if (notificationEnabled(strings)) on else off),
            ),
        )
        add(DiagnosticItem(DiagnosticKey.PERMISSION_STATUS, permissionStatus(strings)))
        val rulesVersion = RulesStore.rulesVersion
        if (rulesVersion > 0uL) {
            add(DiagnosticItem(DiagnosticKey.RULES_VERSION, rulesVersion.toString()))
        }
        // Format waktu ikut bahasa antarmuka aktif, bukan bahasa sistem.
        val stampFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag(LanguageStore.current(strings)))
        LastErrorStore.read()?.let { (code, at) ->
            add(DiagnosticItem(DiagnosticKey.LAST_ERROR, "$code @ ${stampFormat.format(Date(at))}"))
        }
        add(DiagnosticItem(DiagnosticKey.PAIRING_STATUS, pairingStatus(strings)))
        add(DiagnosticItem(DiagnosticKey.REPORT_TIME, stampFormat.format(Date())))
    }

    private fun permissionStatus(context: Context): String = listOf(
        R.string.diag_perm_notification to granted(context, "android.permission.POST_NOTIFICATIONS"),
        R.string.diag_perm_location to granted(context, "android.permission.ACCESS_FINE_LOCATION"),
        R.string.diag_perm_sms to granted(context, "android.permission.READ_SMS"),
        R.string.diag_perm_calls to granted(context, "android.permission.READ_CALL_LOG"),
        R.string.diag_perm_contacts to granted(context, "android.permission.READ_CONTACTS"),
        R.string.diag_perm_camera to granted(context, "android.permission.CAMERA"),
        R.string.diag_perm_mic to granted(context, "android.permission.RECORD_AUDIO"),
    ).joinToString("; ") { (labelRes, ok) ->
        context.getString(labelRes) + "=" + context.getString(if (ok) R.string.diag_on else R.string.diag_off)
    }

    fun label(context: Context, key: DiagnosticKey): String = LanguageStore.wrap(context).getString(
        when (key) {
            DiagnosticKey.APP_VERSION -> R.string.diag_label_app_version
            DiagnosticKey.PLATFORM -> R.string.diag_label_platform
            DiagnosticKey.OS_VERSION -> R.string.diag_label_os_version
            DiagnosticKey.DEVICE_MODEL -> R.string.diag_label_device_model
            DiagnosticKey.SERVICE_STATUS -> R.string.diag_label_service_status
            DiagnosticKey.PERMISSION_STATUS -> R.string.diag_label_permission_status
            DiagnosticKey.RULES_VERSION -> R.string.diag_label_rules_version
            DiagnosticKey.PAIRING_STATUS -> R.string.diag_label_pairing_status
            DiagnosticKey.LAST_ERROR -> R.string.diag_label_last_error
            DiagnosticKey.REPORT_TIME -> R.string.diag_label_report_time
        },
    )

    private fun accessibilityEnabled(context: Context): Boolean =
        enabledService(
            context,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            AppMonitorAccessibilityService::class.java,
        )

    private fun notificationEnabled(context: Context): Boolean =
        enabledService(
            context,
            "enabled_notification_listeners",
            GuardNotificationListenerService::class.java,
        )

    private fun enabledService(context: Context, setting: String, service: Class<*>): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, setting) ?: return false
        val target = ComponentName(context, service)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == target }
    }

    private fun granted(context: Context, permission: String): Boolean {
        if (permission == "android.permission.POST_NOTIFICATIONS" &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            return true
        }
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun pairingStatus(context: Context): String {
        val prefs = context.getSharedPreferences("pairing", Context.MODE_PRIVATE)
        val token = prefs.getString("token", null)
        val host = prefs.getString("host", null)
        return when {
            !token.isNullOrEmpty() -> context.getString(R.string.diag_pairing_paired)
            !host.isNullOrEmpty() -> context.getString(R.string.diag_pairing_pending)
            else -> context.getString(R.string.diag_pairing_unpaired)
        }
    }
}
