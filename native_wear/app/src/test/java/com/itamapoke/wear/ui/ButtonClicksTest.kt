package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ButtonClicksTest {
    private val clicks = ButtonClicks(windowMs = 400)
    private val eat = Command.FeedBerry(1)

    @Test fun outside_a_menu_a_press_acts_at_once() =
        assertEquals(Command.Clean, clicks.press(1_000, nested = false, confirm = Command.Clean))

    @Test fun in_a_menu_a_press_waits_to_see_if_a_second_one_follows() {
        assertNull(clicks.press(1_000, nested = true, confirm = eat))
        assertNull(clicks.due(1_399))
        assertEquals(eat, clicks.due(1_400))
        assertNull(clicks.due(1_500))
    }

    @Test fun two_quick_presses_in_a_menu_go_back_and_do_nothing_else() {
        clicks.press(1_000, nested = true, confirm = eat)
        assertEquals(Command.CloseMenu, clicks.press(1_200, nested = true, confirm = eat))
        assertNull(clicks.due(5_000))
    }

    @Test fun a_double_press_that_started_outside_still_goes_back() {
        // The first press opens the menu, the second leaves it again.
        clicks.press(1_000, nested = false, confirm = Command.OpenFeed)
        assertEquals(Command.CloseMenu, clicks.press(1_200, nested = true, confirm = eat))
    }

    @Test fun quick_presses_outside_a_menu_all_count() {
        // Hatching: three fast presses are three taps on the egg.
        for (at in listOf(1_000L, 1_100L, 1_200L)) {
            assertEquals(Command.TapEgg, clicks.press(at, nested = false, confirm = Command.TapEgg))
        }
    }

    @Test fun after_going_back_the_next_press_starts_over() {
        clicks.press(1_000, nested = true, confirm = eat)
        clicks.press(1_100, nested = true, confirm = eat)
        assertNull(clicks.press(1_200, nested = true, confirm = eat))
        assertEquals(eat, clicks.due(1_600))
    }

    @Test fun touching_or_turning_drops_a_waiting_press() {
        clicks.press(1_000, nested = true, confirm = eat)
        clicks.cancel()
        assertNull(clicks.due(2_000))
    }
}
