package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StarterCursorTest {
    private fun cursor() = StarterCursor(FocusRing(count = 9, stepPx = 40f))

    @Test fun nothing_is_selected_until_the_bezel_moves() {
        // Choosing a starter cannot be undone: a stray button press must not.
        assertNull(cursor().selected)
        assertEquals(0, cursor().page)
    }

    @Test fun the_first_click_selects_the_row_on_show() {
        val c = cursor()
        c.rotate(40f)
        assertEquals(0, c.selected)
    }

    @Test fun clicks_walk_the_starters_and_the_pages_follow() {
        val c = cursor()
        repeat(5) { c.rotate(40f) }
        assertEquals(4, c.selected)
        assertEquals(1, c.page)
    }

    @Test fun anticlockwise_wraps_to_the_last_starter() {
        val c = cursor()
        c.rotate(40f)
        c.rotate(-40f)
        assertEquals(8, c.selected)
        assertEquals(2, c.page)
    }

    @Test fun a_swipe_moves_the_page_and_the_selection_with_it() {
        val c = cursor()
        c.showPage(2)
        assertEquals(2, c.page)
        assertNull(c.selected)
        c.rotate(40f)
        assertEquals(6, c.selected)
        c.showPage(1)
        assertEquals(3, c.selected)
    }
}
