package org.openparentalguard.agent.ui

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Path
import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.PathInterpolator
import org.openparentalguard.agent.R

/**
 * Motion values measured from the AirDroid apps, kept here as the Pagari motion language.
 * Durations: navigation fade 150 ms, content scale 300 ms, refresh rotation 2000 ms.
 */
object PagariMotion {
    const val NAV_FADE_MS = 150L
    const val CONTENT_SCALE_MS = 300L
    const val REFRESH_ROTATE_MS = 2000L
}

/** False when the system "Remove animations" accessibility setting is on. */
fun Context.animationsEnabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

fun Activity.navigateFade() {
    if (!animationsEnabled()) return
    overridePendingTransition(R.anim.pagari_fade_in, R.anim.pagari_fade_out)
}

fun View.enterContent() {
    if (!context.animationsEnabled()) {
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
        .setDuration(PagariMotion.CONTENT_SCALE_MS)
        .setInterpolator(emphasizedDecelerate())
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

/** The emphasized-decelerate curve used by the AirDroid fragment transitions. */
private fun emphasizedDecelerate(): PathInterpolator {
    val path = Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    }
    return PathInterpolator(path)
}
