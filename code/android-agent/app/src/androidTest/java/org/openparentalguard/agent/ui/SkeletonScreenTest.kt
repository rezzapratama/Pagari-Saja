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
import android.widget.Button
import android.widget.LinearLayout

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
        var orientation = 0
        instrumentation.runOnMainSync {
            val container = PagariSkeleton.container(context, 6)
            childCount = container.childCount
            childHeight = container.getChildAt(0).layoutParams.height
            orientation = container.orientation
        }
        assertEquals("skeleton harus punya 6 baris", 6, childCount)
        assertEquals(LinearLayout.VERTICAL, orientation)
        assertTrue(childHeight > 0)
    }

    @Test
    fun permission_summary_skeleton_has_two_rows_in_vertical_order() {
        var childCount = 0
        var orientation = 0
        instrumentation.runOnMainSync {
            val container = PagariSkeleton.container(context, 2)
            childCount = container.childCount
            orientation = container.orientation
        }
        assertEquals("ringkasan izin harus punya 2 baris skeleton", 2, childCount)
        assertEquals(LinearLayout.VERTICAL, orientation)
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
        var savingText = ""
        var finalText = ""
        var skeletonVisibility = View.VISIBLE
        var pendingAfterSkeletonHide = OptimisticState.IDLE
        instrumentation.runOnMainSync {
            val view = PagariSkeleton.row(context)
            val action = Button(context).apply { text = "idle" }
            PagariOptimistic.reset()
            PagariOptimistic.begin(
                immediateAction = {
                    action.text = "saving"
                    PagariSkeleton.show(view)
                },
                onConfirmed = { action.text = "idle" },
            )
            savingText = action.text.toString()
            assertEquals(OptimisticState.PENDING, PagariOptimistic.currentState())
            // Area data selesai memuat saat aksi masih pending.
            PagariSkeleton.hide(view)
            skeletonVisibility = view.visibility
            pendingAfterSkeletonHide = PagariOptimistic.currentState()
            assertEquals("saving", action.text.toString())
            PagariOptimistic.confirm()
            finalText = action.text.toString()
        }
        assertEquals("saving", savingText)
        assertEquals(View.GONE, skeletonVisibility)
        assertEquals(OptimisticState.PENDING, pendingAfterSkeletonHide)
        assertEquals("idle", finalText)
        assertEquals(OptimisticState.IDLE, PagariOptimistic.currentState())
    }
}
