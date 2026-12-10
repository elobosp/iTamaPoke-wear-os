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

    @Test fun play_opens_the_games() =
        assertEquals(Command.OpenGames, idle(202f, 404f))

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

    // The watch's lower button is the bezel's click.
    private fun confirm(
        focused: Action, egg: Boolean = false, sleeping: Boolean = false,
        feed: Boolean = false, food: Int = 0,
    ) = Taps.confirm(egg, sleeping, feed, focused, food)

    @Test fun the_button_does_what_the_focused_button_does() {
        assertEquals(Command.OpenFeed, confirm(Action.Feed))
        assertEquals(Command.OpenGames, confirm(Action.Play))
        assertEquals(Command.ToggleLight, confirm(Action.Light))
        assertEquals(Command.Clean, confirm(Action.Clean))
    }

    @Test fun asleep_the_button_wakes_whatever_was_focused() {
        assertEquals(Command.ToggleLight, confirm(Action.Feed, sleeping = true))
        assertEquals(Command.ToggleLight, confirm(Action.Clean, sleeping = true))
    }

    @Test fun in_the_food_menu_the_button_eats_the_focused_food() {
        assertEquals(Command.FeedBerry(1), confirm(Action.Feed, feed = true, food = 1))
        assertEquals(Command.FeedCandy, confirm(Action.Feed, feed = true, food = 3))
    }

    @Test fun on_an_egg_the_button_taps_the_egg() =
        assertEquals(Command.TapEgg, confirm(Action.Feed, egg = true))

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

    @Test fun the_name_opens_the_menu() {
        assertEquals(Command.OpenMenu, idle(233f, 66f))
        assertEquals(Command.OpenMenu, idle(233f, 66f, sleeping = true))
        assertEquals(Command.TapEgg, idle(233f, 66f, egg = true))
    }

    @Test fun the_button_opens_it_when_the_ring_is_on_the_name() {
        assertEquals(
            Command.OpenMenu,
            Taps.confirm(false, false, false, null, 0, menuFocused = true),
        )
        // Asleep the button only wakes.
        assertEquals(
            Command.ToggleLight,
            Taps.confirm(false, true, false, null, 0, menuFocused = true),
        )
    }

    @Test fun the_expedition_chip_opens_the_expedition_only_while_it_shows() {
        assertEquals(
            Command.OpenExpedition,
            Taps.idle(90f, 152f, false, false, false, expedition = true),
        )
        assertEquals(Command.Caress, Taps.idle(140f, 152f, false, false, false))
        assertEquals(Command.None, Taps.idle(90f, 152f, false, false, false))
    }
}
