package org.openparentalguard.agent.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import org.openparentalguard.agent.R

/** Single-choice bottom sheet in the AirDroid grammar: title, preference rows, check dot. */
fun Context.showPagariSheet(
    title: String,
    options: List<String>,
    checkedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val context = this
    val dialog = Dialog(context)
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    val padH = PagariViews.dp(context, 20)
    val padV = PagariViews.dp(context, 12)
    val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_sheet)
        setPadding(padH, padV, padH, padV)
        addView(TextView(context).apply {
            text = title
            setTextAppearance(R.style.Pagari_Text_Subtitle)
            setPadding(0, padV, 0, padV)
            ViewCompat.setAccessibilityHeading(this, true)
        })
        options.forEachIndexed { index, label ->
            addView(
                PagariViews.row(
                    context,
                    label,
                    summary = if (index == checkedIndex) context.getString(R.string.sheet_selected) else null,
                    statusColorRes = if (index == checkedIndex) R.color.pagari_positive_deep else null,
                    statusDescription = if (index == checkedIndex) context.getString(R.string.sheet_selected) else null,
                ) {
                    onSelect(index)
                    dialog.dismiss()
                },
            )
        }
    }
    dialog.setContentView(column)
    dialog.window?.apply {
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        setGravity(Gravity.BOTTOM)
        setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }
    dialog.show()
    if (context.animationsEnabled()) {
        column.translationY = PagariViews.dp(context, 200).toFloat()
        column.animate().translationY(0f).setDuration(PagariMotion.NAV_FADE_MS).start()
    }
}

/** Sheet bahasa bersama untuk layar utama dan Tentang. */
fun Activity.showLanguageSheet() {
    val codes = LanguageStore.SUPPORTED
    val labels = listOf(
        getString(R.string.lang_id),
        getString(R.string.lang_en),
        getString(R.string.lang_ms),
    )
    val checked = codes.indexOf(LanguageStore.current(this)).coerceAtLeast(0)
    showPagariSheet(getString(R.string.help_language), labels, checked) { which ->
        val code = codes[which]
        if (code != LanguageStore.current(this)) {
            LanguageStore.set(this, code)
            recreate()
        }
    }
}
