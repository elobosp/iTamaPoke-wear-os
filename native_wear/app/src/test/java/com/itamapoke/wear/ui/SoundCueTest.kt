package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundCueTest {
    @Test fun buttons_tap_food_chews_and_petting_has_a_heart() {
        assertEquals(0, soundFor(Command.OpenFeed, sleeping = false))
        assertEquals(0, soundFor(Command.Clean, sleeping = false))
        assertEquals(0, soundFor(Command.ToggleLight, sleeping = true))
        assertEquals(0, soundFor(Command.TapEgg, sleeping = false))
        assertEquals(0, soundFor(Command.ChooseStarter(1), sleeping = false))
        assertEquals(1, soundFor(Command.FeedBerry(2), sleeping = false))
        assertEquals(1, soundFor(Command.FeedCandy, sleeping = false))
        assertEquals(3, soundFor(Command.Caress, sleeping = false))
    }

    @Test fun a_sleeping_pet_is_stroked_in_silence() =
        assertNull(soundFor(Command.Caress, sleeping = true))

    @Test fun nothing_happening_makes_no_sound() {
        assertNull(soundFor(Command.None, sleeping = false))
        assertNull(soundFor(Command.CloseMenu, sleeping = false))
    }
}
