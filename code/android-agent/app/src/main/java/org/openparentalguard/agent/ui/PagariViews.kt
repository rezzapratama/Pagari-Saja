package org.openparentalguard.agent.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R

/** Small building blocks shared by the Pagari screens. */
object PagariViews {
    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun section(context: Context, title: String): TextView =
        TextView(context).apply {
            text = title.uppercase()
            setTextAppearance(R.style.Pagari_Text_Hint)
            setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
            letterSpacing = 0.08f
            setPadding(dp(context, 4), dp(context, 20), 0, dp(context, 8))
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
                })
            }
            if (onClick != null) {
                addView(TextView(context).apply {
                    text = "\u203A"
                    textSize = 22f
                    setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
                    setPadding(dp(context, 8), 0, 0, 0)
                })
            }
            if (onClick != null) {
                setBackgroundResource(R.drawable.bg_row)
                setOnClickListener { onClick() }
            }
        }
}
