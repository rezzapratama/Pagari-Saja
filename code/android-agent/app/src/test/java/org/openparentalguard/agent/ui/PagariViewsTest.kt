package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PagariViewsTest {
    @Test
    fun cappedDp_bounds_reading_width_at_640() {
        assertEquals(360, PagariViews.cappedDp(360))
        assertEquals(640, PagariViews.cappedDp(640))
        assertEquals(640, PagariViews.cappedDp(800))
    }

    @Test
    fun cappedWidthPx_respects_constrained_parent_and_tablet_cap() {
        assertEquals(300, PagariViews.cappedWidthPx(300, 640))
        assertEquals(640, PagariViews.cappedWidthPx(1000, 640))
        assertEquals(640, PagariViews.cappedWidthPx(640, 640))
    }
}
