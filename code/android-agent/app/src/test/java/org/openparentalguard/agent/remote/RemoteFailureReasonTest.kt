package org.openparentalguard.agent.remote

import org.junit.Assert.assertEquals
import org.junit.Test

// Tes-dulu (045, FR-006): chooseFailureReason belum ada sampai implementasi masuk.
class RemoteFailureReasonTest {

    private fun reason(
        consent: Boolean = true,
        expired: Boolean = false,
        appAllowed: Boolean = true,
        channelOn: Boolean = true,
        cameraGranted: Boolean = true,
        captured: Boolean = true,
        tooLarge: Boolean = false,
    ) = chooseFailureReason(consent, expired, appAllowed, channelOn, cameraGranted, captured, tooLarge)

    @Test
    fun withoutConsentTheReasonIsNoConsent() {
        assertEquals("no_consent", reason(consent = false))
    }

    @Test
    fun anExpiredRequestIsReportedAsExpired() {
        assertEquals("expired", reason(expired = true))
    }

    @Test
    fun appNotificationsOffIsNotificationsOff() {
        assertEquals("notifications_off", reason(appAllowed = false, channelOn = false))
    }

    @Test
    fun channelBlockedOnlyWhenTheAppIsAllowedButTheChannelIsOff() {
        assertEquals("channel_blocked", reason(appAllowed = true, channelOn = false))
    }

    @Test
    fun cameraWithoutPermissionIsCameraPermissionDenied() {
        assertEquals("camera_permission_denied", reason(cameraGranted = false, captured = false))
    }

    @Test
    fun cameraWithPermissionButNoFrameIsCaptureFailed() {
        assertEquals("capture_failed", reason(cameraGranted = true, captured = false))
    }

    @Test
    fun anOversizedFrameIsTooLarge() {
        assertEquals("too_large", reason(tooLarge = true))
    }

    @Test
    fun whenSeveralConditionsHoldTheEarlierOneInTheFixedOrderWins() {
        assertEquals(
            "no_consent",
            reason(consent = false, expired = true, appAllowed = false, captured = false),
        )
        assertEquals(
            "notifications_off",
            reason(appAllowed = false, channelOn = false),
        )
        assertEquals(
            "camera_permission_denied",
            reason(cameraGranted = false, captured = false, tooLarge = true),
        )
    }
}
