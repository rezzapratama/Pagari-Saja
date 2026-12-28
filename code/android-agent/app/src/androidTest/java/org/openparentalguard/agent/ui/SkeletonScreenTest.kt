package org.openparentalguard.agent.ui

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R

@RunWith(AndroidJUnit4::class)
class SkeletonScreenTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun skeleton_shows_immediately_and_hides_when_ready() {
        var visible = View.GONE
        var hidden = View.VISIBLE
        instrumentation.runOnMainSync {
            val view = PagariSkeleton.row(context)
            PagariSkeleton.show(view)
            visible = view.visibility
            PagariSkeleton.hide(view)
            hidden = view.visibility
        }
        assertEquals(View.VISIBLE, visible)
        assertEquals(View.GONE, hidden)
    }

    @Test
    fun skeleton_container_matches_row_count() {
        var childCount = 0
        var childHeight = 0
        instrumentation.runOnMainSync {
            val container = PagariSkeleton.container(context, 6)
            childCount = container.childCount
            childHeight = container.getChildAt(0).layoutParams.height
        }
        assertEquals("skeleton harus punya 6 baris", 6, childCount)
        assertTrue(childHeight > 0)
    }

    @Test
    fun skeleton_stops_on_failure() {
        var visibility = View.VISIBLE
        instrumentation.runOnMainSync {
            val view = PagariSkeleton.row(context)
            PagariSkeleton.show(view)
            PagariSkeleton.hide(view)
            visibility = view.visibility
        }
        assertEquals(View.GONE, visibility)
    }

    @Test
    fun skeleton_dimension_is_24dp_menu_icon() {
        val px = context.resources.getDimensionPixelSize(R.dimen.icon_menu)
        val dp = (px / context.resources.displayMetrics.density).toInt()
        assertEquals(24, dp)
    }

    @Test
    fun optimistic_and_skeleton_can_be_active_together() {
        var visible = View.GONE
        var hidden = View.VISIBLE
        instrumentation.runOnMainSync {
            val view = PagariSkeleton.row(context)
            PagariOptimistic.reset()
            PagariOptimistic.begin(immediateAction = { PagariSkeleton.show(view) })
            visible = view.visibility
            assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
            PagariOptimistic.confirm()
            PagariSkeleton.hide(view)
            hidden = view.visibility
        }
        assertEquals(View.VISIBLE, visible)
        assertEquals(View.GONE, hidden)
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }
}
