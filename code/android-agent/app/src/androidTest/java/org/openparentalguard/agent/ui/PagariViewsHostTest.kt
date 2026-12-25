package org.openparentalguard.agent.ui

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PagariViewsHostTest {
    @Test
    fun cappedHost_never_exceeds_the_available_parent_width() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val density = context.resources.displayMetrics.density
        val child = View(context)
        val host = PagariViews.cappedContentHost(context, child)
        val parentWidth = (300 * density).toInt()
        val parentHeight = (500 * density).toInt()

        host.measure(
            View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(parentHeight, View.MeasureSpec.EXACTLY),
        )

        assertEquals("host mengikuti lebar induk yang sempit", parentWidth, host.measuredWidth)
        assertEquals("anak tidak boleh melebihi induk", parentWidth, child.measuredWidth)
    }
}
