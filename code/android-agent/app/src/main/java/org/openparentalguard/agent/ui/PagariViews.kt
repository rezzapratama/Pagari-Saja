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

    fun cappedDp(screenDp: Int, maxDp: Int = 640): Int = minOf(screenDp, maxDp)

    fun cappedWidthPx(availablePx: Int, maxPx: Int): Int = minOf(availablePx.coerceAtLeast(0), maxPx)

    /**
     * Reading width for content. Fills phones, caps at [maxDp] on tablets so text lines
     * stay readable instead of stretching edge to edge.
     */
    fun cappedContentWidth(context: Context, maxDp: Int = 640): Int {
        val screenDp = context.resources.configuration.screenWidthDp
        return (cappedDp(screenDp, maxDp) * context.resources.displayMetrics.density).toInt()
    }

    /** Centers [content] in a parent-aware column capped at [maxDp]. Phones stay full width. */
    fun cappedContentHost(context: Context, content: View, maxDp: Int = 640): FrameLayout =
        CappedHost(context, cappedContentWidth(context, maxDp)).apply {
            addView(
                content,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER_HORIZONTAL,
                ),
            )
        }

    /** Centers a toolbar or top bar at the reading width on tablets. */
    fun cappedBar(context: Context, bar: View, maxDp: Int = 640): FrameLayout =
        CappedHost(context, cappedContentWidth(context, maxDp)).apply {
            addView(
                bar,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL,
                ),
            )
        }

    /** Ikon 24 dp dengan tint dari warna tema. Tanpa deskripsi, ikon dekoratif dan dilewati TalkBack. */
    fun icon(
        context: Context,
        iconRes: Int,
        contentDescription: String,
        tintRes: Int,
    ): ImageView =
        ImageView(context).apply {
            val effectiveIcon = if (iconRes == 0) R.drawable.ic_menu_generic else iconRes
            setImageResource(effectiveIcon)
            val tint = ContextCompat.getColor(context, tintRes)
            setColorFilter(tint)
            this.contentDescription = contentDescription.ifEmpty { null }
            importantForAccessibility = if (contentDescription.isEmpty()) {
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
            } else {
                View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            }
            scaleType = ImageView.ScaleType.CENTER
            layoutParams = LinearLayout.LayoutParams(
                context.resources.getDimensionPixelSize(R.dimen.icon_menu),
                context.resources.getDimensionPixelSize(R.dimen.icon_menu),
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
                    if (activity.isFinishing) return@setOnClickListener
                    activity.findViewById<View>(android.R.id.content)?.exitContent {
                        activity.finish()
                        activity.navigateSlideDebounced()
                    }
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
        iconRes: Int? = null,
        iconTintRes: Int? = null,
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
            if (iconRes != null) {
                addView(icon(context, iconRes, statusDescription.orEmpty(), iconTintRes ?: statusColorRes ?: R.color.pagari_icon_active).apply {
                    // Ikon dekoratif di baris yang dapat diklik; baris sendiri membaca rowDescription.
                    if (onClick != null) {
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                }, LinearLayout.LayoutParams(
                    context.resources.getDimensionPixelSize(R.dimen.icon_menu),
                    context.resources.getDimensionPixelSize(R.dimen.icon_menu),
                ).apply { marginEnd = dp(context, 8) })
            }
            val labels = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            labels.addView(TextView(context).apply {
                text = title
                setTextAppearance(R.style.Pagari_Text_Body)
                setTextColor(ContextCompat.getColor(context, R.color.pagari_text))
            })
            if (summary != null) {
                labels.addView(TextView(context).apply {
                    id = R.id.status_summary
                    text = summary
                    setTextAppearance(R.style.Pagari_Text_Hint)
                    setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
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

/** Measures its child at the smaller of available width and the reading cap. */
private class CappedHost(context: Context, private val maxWidthPx: Int) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val availableWidth = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            maxWidthPx
        } else {
            widthSize - paddingLeft - paddingRight
        }
        val targetWidth = PagariViews.cappedWidthPx(availableWidth, maxWidthPx)
        var maxHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val params = child.layoutParams
            val childWidth = MeasureSpec.makeMeasureSpec(targetWidth, MeasureSpec.EXACTLY)
            val heightLimit = if (params.height >= 0) {
                params.height
            } else {
                (MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom).coerceAtLeast(0)
            }
            val heightMode = if (params.height == LayoutParams.WRAP_CONTENT) {
                MeasureSpec.AT_MOST
            } else {
                MeasureSpec.EXACTLY
            }
            child.measure(childWidth, MeasureSpec.makeMeasureSpec(heightLimit, heightMode))
            maxHeight = maxOf(maxHeight, child.measuredHeight)
        }
        setMeasuredDimension(
            resolveSize(targetWidth + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(maxHeight + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }
}
