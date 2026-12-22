package org.openparentalguard.agent.permission

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.service.AppMonitorAccessibilityService
import org.openparentalguard.agent.service.WebFilterService
import uniffi.opg_core.HealthSnapshot
import uniffi.opg_core.PermissionState
import uniffi.opg_core.PermissionStatus
import uniffi.opg_core.capabilities as opgCapabilities
import uniffi.opg_core.isCore as opgIsCore
import uniffi.opg_core.overall as opgOverall

/**
 * Menyusun status izin dari pembaca platform.
 * Semua aturan tingkat dan ringkasan tetap di opg-core.
 */
class PermissionCatalog(
    private val reader: PermissionStatusReader,
    private val now: () -> ULong = { System.currentTimeMillis().toULong() },
) {
    fun states(): List<PermissionState> =
        opgCapabilities().map { cap ->
            val status = reader.read(cap.id)
            PermissionState(
                cap.id,
                status,
                now(),
                if (status == PermissionStatus.INACTIVE) "not_granted" else null,
            )
        }

    fun snapshot(childId: String, appVersion: String): HealthSnapshot {
        val states = states()
        return snapshotOf(states, childId, appVersion, now())
    }
}

private const val SCHEMA_VERSION = 1u

/** Snapshot dari status yang sudah dibaca. */
fun snapshotOf(
    states: List<PermissionState>,
    childId: String,
    appVersion: String,
    nowMs: ULong,
): HealthSnapshot =
    HealthSnapshot(SCHEMA_VERSION, childId, opgOverall(states), states, appVersion, nowMs)

/** Kemampuan inti yang belum aktif. "Tidak didukung" tidak dihitung mati. */
fun inactiveCoreCapabilities(states: List<PermissionState>): List<String> =
    opgCapabilities().map { it.id }.filter { opgIsCore(it) }.filter { id ->
        val status = states.firstOrNull { it.capabilityId == id }?.status
        status != PermissionStatus.ACTIVE && status != PermissionStatus.UNSUPPORTED
    }

/** True bila status berbeda dari catatan sebelumnya. */
fun statesChanged(previous: Map<String, PermissionStatus>, states: List<PermissionState>): Boolean =
    states.size != previous.size || states.any { previous[it.capabilityId] != it.status }

/** Pembaca status nyata dari Android. */
class AndroidPermissionStatusReader(private val context: Context) : PermissionStatusReader {
    override fun read(capabilityId: String): PermissionStatus = when (capabilityId) {
        "accessibility" -> flag(accessibilityOn())
        "app_limit" -> flag(accessibilityOn() && Settings.canDrawOverlays(context))
        "usage_access" -> flag(hasUsageAccess())
        "notification_access" -> flag(
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName),
        )
        "location" -> flag(
            granted(Manifest.permission.ACCESS_FINE_LOCATION) ||
                granted(Manifest.permission.ACCESS_COARSE_LOCATION),
        )
        "social_detection" -> flag(accessibilityOn())
        "website_restriction" -> flag(accessibilityOn() && WebFilterService.isRunning)
        "battery_optimization" -> flag(
            context.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName),
        )
        else -> PermissionStatus.UNSUPPORTED
    }

    private fun flag(ok: Boolean) =
        if (ok) PermissionStatus.ACTIVE else PermissionStatus.INACTIVE

    private fun accessibilityOn(): Boolean = AppMonitorAccessibilityService.isOn(context)

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
