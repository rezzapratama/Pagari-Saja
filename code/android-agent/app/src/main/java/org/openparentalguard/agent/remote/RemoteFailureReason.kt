package org.openparentalguard.agent.remote

/**
 * Memilih satu alasan kegagalan sesi kamera (FR-006). Urutannya tetap:
 * no_consent, expired, notifications_off, channel_blocked, camera_permission_denied,
 * capture_failed, too_large. Fungsi murni agar bisa diuji tanpa Android.
 */
fun chooseFailureReason(
    consent: Boolean,
    expired: Boolean,
    appAllowed: Boolean,
    channelOn: Boolean,
    cameraGranted: Boolean,
    captured: Boolean,
    tooLarge: Boolean,
): String = when {
    !consent -> "no_consent"
    expired -> "expired"
    !appAllowed -> "notifications_off"
    !channelOn -> "channel_blocked"
    !captured && !cameraGranted -> "camera_permission_denied"
    !captured -> "capture_failed"
    tooLarge -> "too_large"
    else -> "capture_failed"
}
