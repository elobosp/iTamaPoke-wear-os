package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TapsTest {
    private fun idle(x: Float, y: Float, egg: Boolean = false, sleeping: Boolean = false, feed: Boolean = false) =
        Taps.idle(x, y, egg, sleeping, feed)

    @Test fun buttons_map_to_their_commands() {
        assertEquals(Command.OpenFeed, idle(140f, 390f))
        assertEquals(Command.ToggleLight, idle(264f, 404f))
        assertEquals(Command.Clean, idle(326f, 390f))
    }

    @Test fun play_does_nothing_until_the_games_exist() =
        assertEquals(Command.None, idle(202f, 404f))

    @Test fun asleep_only_the_light_answers() {
        assertEquals(Command.None, idle(140f, 390f, sleeping = true))
        assertEquals(Command.None, idle(326f, 390f, sleeping = true))
        assertEquals(Command.ToggleLight, idle(264f, 404f, sleeping = true))
    }

    @Test fun any_tap_on_an_egg_taps_the_egg() {
        assertEquals(Command.TapEgg, idle(233f, 200f, egg = true))
        assertEquals(Command.TapEgg, idle(140f, 390f, egg = true))
    }

    @Test fun the_food_menu_takes_the_tap() {
        assertEquals(Command.FeedBerry(0), idle(110f, 300f, feed = true))
        assertEquals(Command.FeedBerry(2), idle(250f, 300f, feed = true))
        assertEquals(Command.FeedCandy, idle(340f, 300f, feed = true))
        assertEquals(Command.CloseMenu, idle(140f, 390f, feed = true))
    }

    @Test fun tapping_the_creature_pets_it() {
        assertEquals(Command.Caress, idle(233f, 200f))
        assertEquals(Command.None, idle(40f, 200f))
    }

    // With the bezel's focus showing, a tap anywhere off the buttons confirms it.
    @Test fun a_tap_off_the_buttons_confirms_the_focused_action() {
        assertEquals(Command.Clean, Taps.idle(233f, 200f, false, false, false, focused = Action.Clean))
        assertEquals(Command.OpenFeed, Taps.idle(40f, 150f, false, false, false, focused = Action.Feed))
    }

    @Test fun tapping_a_button_wins_over_the_focus() =
        assertEquals(Command.ToggleLight, Taps.idle(264f, 404f, false, false, false, focused = Action.Clean))

    @Test fun asleep_the_focus_cannot_do_what_a_tap_cannot() {
        assertEquals(Command.None, Taps.idle(233f, 200f, false, true, false, focused = Action.Clean))
        assertEquals(Command.ToggleLight, Taps.idle(233f, 200f, false, true, false, focused = Action.Light))
    }

    @Test fun in_the_food_menu_a_tap_off_it_eats_the_focused_food() {
        assertEquals(Command.FeedBerry(1), Taps.idle(233f, 150f, false, false, true, focusedFood = 1))
        assertEquals(Command.FeedCandy, Taps.idle(233f, 150f, false, false, true, focusedFood = 3))
        assertEquals(Command.FeedBerry(0), Taps.idle(110f, 300f, false, false, true, focusedFood = 3))
    }

    @Test fun starter_rows_choose_the_slot_on_the_current_page() {
        assertEquals(Command.ChooseStarter(0), Taps.starter(233f, 150f, page = 0, count = 9))
        assertEquals(Command.ChooseStarter(7), Taps.starter(233f, 240f, page = 2, count = 9))
        assertEquals(Command.None, Taps.starter(233f, 364f, page = 2, count = 8))
        assertEquals(Command.NextLanguage, Taps.starter(350f, 100f, page = 0, count = 9))
        assertEquals(Command.None, Taps.starter(233f, 430f, page = 0, count = 9))
    }

    @Test fun pages_stop_at_both_ends() {
        assertEquals(1, Taps.page(0, +1, 9))
        assertEquals(0, Taps.page(0, -1, 9))
        assertEquals(2, Taps.page(2, +1, 9))
        assertEquals(0, Taps.page(0, +1, 0))
    }
}
