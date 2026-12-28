package org.openparentalguard.agent.ui

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import org.openparentalguard.agent.R

/**
 * Motion values measured from the AirDroid apps, kept here as the Pagari motion language.
 * Durations: navigation fade 150 ms, content scale 300 ms, slide 250 ms, refresh rotation 2000 ms.
 */
object PagariMotion {
    const val NAV_FADE_MS = 150L
    const val CONTENT_SCALE_MS = 300L
    const val SLIDE_MS = 250L
    const val REFRESH_ROTATE_MS = 2000L
    const val MAX_TRANSITION_MS = 300L
    const val DEBOUNCE_MS = 200L

    /** Kurangi animasi: durasi menjadi 0 sehingga enter/exit tampil seketika. */
    fun animatedDuration(enabled: Boolean, durationMs: Long): Long =
        if (enabled) durationMs else 0L
}

/** False when the system "Remove animations" accessibility setting is on. */
fun Context.animationsEnabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

fun Activity.navigateFade() {
    if (!animationsEnabled()) return
    overridePendingTransition(R.anim.pagari_fade_in, R.anim.pagari_fade_out)
}

/** Transisi slide halus untuk navigasi antar layar. */
fun Activity.navigateSlide() {
    if (!animationsEnabled()) return
    overridePendingTransition(R.anim.pagari_slide_in, R.anim.pagari_slide_out)
}

fun View.enterContent() {
    val enabled = context.animationsEnabled()
    if (!enabled) {
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
        return
    }
    alpha = 0f
    scaleX = 0.85f
    scaleY = 0.85f
    animate()
        .alpha(1f)
        .scaleX(1f)
        .scaleY(1f)
        .setDuration(PagariMotion.animatedDuration(enabled, PagariMotion.CONTENT_SCALE_MS))
        .setInterpolator(easeOut())
        .start()
}

fun View.exitContent(onEnd: (() -> Unit)? = null) {
    val enabled = context.animationsEnabled()
    if (!enabled) {
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
        onEnd?.invoke()
        return
    }
    animate()
        .alpha(0f)
        .scaleX(0.95f)
        .scaleY(0.95f)
        .setDuration(PagariMotion.animatedDuration(enabled, PagariMotion.SLIDE_MS))
        .setInterpolator(easeOut())
        .withEndAction { onEnd?.invoke() }
        .start()
}

fun View.startRefreshRotation(): ObjectAnimator {
    val animator = ObjectAnimator.ofFloat(this, View.ROTATION, 0f, 360f).apply {
        duration = PagariMotion.REFRESH_ROTATE_MS
        repeatCount = ObjectAnimator.INFINITE
        interpolator = AccelerateDecelerateInterpolator()
    }
    if (context.animationsEnabled()) animator.start()
    return animator
}

/** Ease-out: mulai cepat, diakhiri lambat. */
fun easeOut(): Interpolator = PathInterpolator(0f, 0f, 0.2f, 1f)

private var lastNavigationAt = 0L

/** Cegah transisi berulang saat tombol ditekan cepat. */
fun Activity.navigateSlideDebounced() {
    val now = System.currentTimeMillis()
    if (now - lastNavigationAt < PagariMotion.DEBOUNCE_MS) return
    lastNavigationAt = now
    navigateSlide()
}
