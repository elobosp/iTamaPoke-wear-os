package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BezelCursorTest {
    private fun cursor() = BezelCursor(FocusRing(count = 4, stepPx = 40f), holdMs = 5_000)

    @Test fun nothing_is_focused_until_the_bezel_moves() = assertNull(cursor().focused(0))

    @Test fun the_first_click_shows_the_focus_where_it_is() {
        val c = cursor()
        c.rotate(40f, 1_000)
        assertEquals(0, c.focused(1_000))
    }

    @Test fun later_clicks_move_it() {
        val c = cursor()
        c.rotate(40f, 1_000)
        c.rotate(40f, 1_100)
        c.rotate(40f, 1_200)
        assertEquals(2, c.focused(1_200))
    }

    @Test fun the_focus_goes_away_and_comes_back_where_it_was() {
        val c = cursor()
        c.rotate(40f, 0)
        c.rotate(40f, 10)
        assertEquals(1, c.focused(5_009))
        assertNull(c.focused(5_010))
        c.rotate(40f, 20_000)
        assertEquals(1, c.focused(20_000))
    }

    @Test fun showing_and_hiding() {
        val c = cursor()
        c.show(100)
        assertEquals(0, c.focused(100))
        c.hide()
        assertNull(c.focused(100))
    }
}
