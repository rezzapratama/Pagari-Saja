package org.openparentalguard.agent.ui

import android.animation.Animator
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R

/** Skeleton screen: baris placeholder dengan shimmer halus, dukungan kurangi animasi. */
object PagariSkeleton {
    private const val MAX_DURATION_MS = 5000L
    private const val SHIMMER_MS = 1200L

    /** Satu baris placeholder dengan latar abu-abu halus dan shimmer opsional. */
    fun row(context: Context, heightDp: Int = 16): View =
        View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ContextCompat.getColor(context, R.color.pagari_border_subtle))
                cornerRadius = context.resources.displayMetrics.density * 2f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                PagariViews.dp(context, heightDp),
            ).apply { bottomMargin = PagariViews.dp(context, 8) }
            if (context.animationsEnabled() && Looper.myLooper() == Looper.getMainLooper()) {
                startShimmer()
            } else {
                alpha = 0.4f
            }
        }

    private fun View.startShimmer() {
        alpha = 0.3f
        val animator = ObjectAnimator.ofFloat(this, View.ALPHA, 0.3f, 1f).apply {
            duration = SHIMMER_MS
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        setTag(R.id.skeleton_shimmer, animator)
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                cancelShimmer(v)
            }
        })
        animator.start()
    }

    private fun cancelShimmer(view: View) {
        (view.getTag(R.id.skeleton_shimmer) as? Animator)?.cancel()
        view.setTag(R.id.skeleton_shimmer, null)
        view.animate().cancel()
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) cancelShimmer(view.getChildAt(i))
        }
    }

    /** Kontainer skeleton dengan [rowCount] baris placeholder. */
    fun container(context: Context, rowCount: Int): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            for (i in 0 until rowCount) {
                addView(row(context))
            }
        }

    /** Tampilkan skeleton. */
    fun show(view: View) {
        view.visibility = View.VISIBLE
        view.alpha = 1f
    }

    /** Sembunyikan skeleton dan hentikan seluruh animator baris. */
    fun hide(view: View) {
        view.visibility = View.GONE
        val token = view.getTag(R.id.skeleton_timeout) as? Runnable
        if (token != null) {
            Handler(Looper.getMainLooper()).removeCallbacks(token)
            view.setTag(R.id.skeleton_timeout, null)
        }
        cancelShimmer(view)
    }

    /** Tampilkan skeleton, sembunyikan setelah [MAX_DURATION_MS] lalu panggil [onTimeout]. */
    fun withTimeout(view: View, onTimeout: () -> Unit) {
        val token = Runnable {
            if (view.visibility == View.VISIBLE) {
                view.setTag(R.id.skeleton_timeout, null)
                hide(view)
                onTimeout()
            }
        }
        view.setTag(R.id.skeleton_timeout, token)
        Handler(Looper.getMainLooper()).postDelayed(token, MAX_DURATION_MS)
    }
}
