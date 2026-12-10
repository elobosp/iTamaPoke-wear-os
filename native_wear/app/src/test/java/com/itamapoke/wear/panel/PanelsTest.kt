package com.itamapoke.wear.panel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelsTest {
    private val panels = Panels(stepPx = 40f)
    private fun turn(slots: Int) = panels.rotate(40f * slots, rows = 4)

    @Test fun it_is_closed_until_something_opens_it() {
        assertNull(panels.screen)
        assertFalse(panels.isOpen)
        panels.open(Screen.Menu)
        assertEquals(Screen.Menu, panels.screen)
        assertEquals(0, panels.selected)
    }

    @Test fun the_bezel_moves_through_the_rows_and_wraps() {
        panels.open(Screen.Menu)
        turn(2)
        assertEquals(2, panels.selected)
        turn(3)
        assertEquals(1, panels.selected)
        turn(-2)
        assertEquals(3, panels.selected)
    }

    @Test fun back_returns_to_the_row_the_player_left() {
        panels.open(Screen.Menu)
        turn(1)
        panels.push(Screen.Card)
        assertEquals(0, panels.selected)
        turn(3)
        panels.push(Screen.Medals)
        panels.back()
        assertEquals(Screen.Card, panels.screen)
        assertEquals(3, panels.selected)
        panels.back()
        assertEquals(1, panels.selected)
        panels.back()
        assertFalse(panels.isOpen)
    }

    @Test fun a_list_that_got_shorter_pulls_the_selection_in() {
        panels.open(Screen.Expedition)
        turn(3)
        panels.fit(rows = 2)
        assertEquals(1, panels.selected)
        panels.fit(rows = 0)
        assertEquals(0, panels.selected)
    }

    @Test fun opening_starts_over() {
        panels.open(Screen.Menu)
        turn(2)
        panels.push(Screen.Card)
        panels.open(Screen.Settings)
        assertEquals(Screen.Settings, panels.screen)
        assertEquals(0, panels.selected)
        panels.back()
        assertFalse(panels.isOpen)
    }

    @Test fun a_finger_scroll_moves_the_selection() {
        panels.open(Screen.Box)
        panels.fit(rows = 9)
        panels.select(5)
        assertEquals(5, panels.selected)
        panels.select(40)
        assertEquals(8, panels.selected)
        panels.close()
        assertTrue(!panels.isOpen)
    }

    @Test fun a_screen_that_changes_state_lands_on_a_harmless_row() {
        panels.open(Screen.Expedition)
        panels.fit(8, state = 1, rest = 0)
        panels.select(1)
        panels.fit(8, state = 1, rest = 0)
        assertEquals(1, panels.selected)
        panels.fit(8, state = 0, rest = 3)
        assertEquals(3, panels.selected)
    }

    @Test fun the_first_look_at_a_screen_keeps_its_selection() {
        panels.open(Screen.Expedition)
        panels.fit(8, state = 1, rest = 0)
        panels.push(Screen.TrainChoice)
        panels.fit(3)
        panels.back()
        panels.select(2)
        panels.fit(8, state = 0, rest = 3)
        assertEquals(2, panels.selected)
    }
}
