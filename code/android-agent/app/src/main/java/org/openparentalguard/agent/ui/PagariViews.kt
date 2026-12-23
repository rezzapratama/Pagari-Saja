package org.openparentalguard.agent.ui

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R

/** Small building blocks shared by the Pagari screens. */
object PagariViews {
    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    /**
     * Reading width for content. Fills phones, caps at [maxDp] on tablets so text lines
     * stay readable instead of stretching edge to edge.
     */
    fun cappedContentWidth(context: Context, maxDp: Int = 640): Int {
        val screenDp = context.resources.configuration.screenWidthDp
        return (minOf(screenDp, maxDp) * context.resources.displayMetrics.density).toInt()
    }

    /** Centers [content] in a column capped at [maxDp]. Phones stay full width. */
    fun cappedContentHost(context: Context, content: View, maxDp: Int = 640): FrameLayout =
        FrameLayout(context).apply {
            addView(
                content,
                FrameLayout.LayoutParams(
                    cappedContentWidth(context, maxDp),
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER_HORIZONTAL,
                ),
            )
        }

    /** Toolbar bersama: ikon kembali 48 dp dengan ripple, lalu judul satu baris. */
    fun toolbar(activity: Activity, title: String): LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val padH = activity.resources.getDimensionPixelSize(R.dimen.space_lg)
            val padV = activity.resources.getDimensionPixelSize(R.dimen.space_md)
            val gap = activity.resources.getDimensionPixelSize(R.dimen.space_sm)
            val target = activity.resources.getDimensionPixelSize(R.dimen.touch_target)
            setPadding(padH, padV, padH, padV)
            addView(ImageView(activity).apply {
                setImageResource(R.drawable.ic_arrow_back)
                contentDescription = activity.getString(R.string.back)
                scaleType = ImageView.ScaleType.CENTER
                val out = TypedValue()
                activity.theme.resolveAttribute(
                    android.R.attr.selectableItemBackgroundBorderless,
                    out,
                    true,
                )
                setBackgroundResource(out.resourceId)
                setOnClickListener {
                    activity.finish()
                    activity.navigateFade()
                }
            }, LinearLayout.LayoutParams(target, target))
            addView(TextView(activity).apply {
                text = title
                setTextAppearance(R.style.Pagari_Text_Title)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(gap, 0, 0, 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ViewCompat.setAccessibilityHeading(this, true)
                }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

    fun section(context: Context, title: String): TextView =
        TextView(context).apply {
            text = title.uppercase()
            setTextAppearance(R.style.Pagari_Text_Hint)
            setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
            letterSpacing = 0.08f
            setPadding(dp(context, 4), dp(context, 20), 0, dp(context, 8))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ViewCompat.setAccessibilityHeading(this, true)
            }
        }

    fun card(context: Context): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(dp(context, 16), dp(context, 8), dp(context, 16), dp(context, 8))
        }

    fun divider(context: Context): View =
        View(context).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.pagari_border_subtle))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1))
        }

    fun row(
        context: Context,
        title: String,
        summary: String? = null,
        statusColorRes: Int? = null,
        statusDescription: String? = null,
        onClick: (() -> Unit)? = null,
    ): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = onClick != null
            isFocusable = onClick != null
            minimumHeight = context.resources.getDimensionPixelSize(R.dimen.touch_target)
            setPadding(0, dp(context, 14), 0, dp(context, 14))
            val labels = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            labels.addView(TextView(context).apply {
                text = title
                setTextAppearance(R.style.Pagari_Text_Body)
                setTextColor(ContextCompat.getColor(context, R.color.pagari_text))
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
            })
            if (summary != null) {
                labels.addView(TextView(context).apply {
                    id = R.id.status_summary
                    text = summary
                    setTextAppearance(R.style.Pagari_Text_Hint)
                    setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
                    maxLines = 2
                    setPadding(0, dp(context, 2), 0, 0)
                })
            }
            addView(labels)
            if (statusColorRes != null) {
                addView(View(context).apply {
                    id = R.id.status_dot
                    layoutParams = LinearLayout.LayoutParams(dp(context, 8), dp(context, 8)).apply {
                        marginEnd = dp(context, 8)
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(ContextCompat.getColor(context, statusColorRes))
                    }
                    // A clickable row reads its own combined description instead.
                    if (onClick != null) {
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    } else {
                        contentDescription = statusDescription
                    }
                })
            }
            if (onClick != null) {
                addView(ImageView(context).apply {
                    id = R.id.row_chevron
                    setImageResource(R.drawable.ic_chevron_right)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(dp(context, 24), dp(context, 24)).apply {
                    marginStart = dp(context, 8)
                })
            }
            if (onClick != null) {
                contentDescription = rowDescription(title, summary, statusDescription)
                labels.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                setBackgroundResource(R.drawable.bg_row)
                setOnClickListener { onClick() }
            }
        }
}
