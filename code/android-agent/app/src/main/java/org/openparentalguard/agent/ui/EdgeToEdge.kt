package org.openparentalguard.agent.ui

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import org.openparentalguard.agent.R

/**
 * Target SDK 35 draws edge to edge by default. Keep the content clear of the
 * system bars and the keyboard by adding their insets to the view's padding.
 */
fun Activity.applyEdgeToEdgeInsets(content: View) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val lightSystemBars = resources.getBoolean(R.bool.pagari_light_system_bars)
    WindowCompat.getInsetsController(window, content).apply {
        isAppearanceLightStatusBars = lightSystemBars
        isAppearanceLightNavigationBars = lightSystemBars
    }
    val left = content.paddingLeft
    val top = content.paddingTop
    val right = content.paddingRight
    val bottom = content.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime(),
        )
        view.updatePadding(
            left = left + bars.left,
            top = top + bars.top,
            right = right + bars.right,
            bottom = bottom + bars.bottom,
        )
        insets
    }
    ViewCompat.requestApplyInsets(content)
}
