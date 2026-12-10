package com.itamapoke.wear.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundModeTest {
    @Test fun silent_vibrate_full_and_round_again() {
        assertEquals(SoundMode.Vibrate, SoundMode.Silent.next())
        assertEquals(SoundMode.Full, SoundMode.Vibrate.next())
        assertEquals(SoundMode.Silent, SoundMode.Full.next())
    }

    @Test fun only_full_makes_noise_and_silent_does_not_even_buzz() {
        assertFalse(SoundMode.Silent.buzzes || SoundMode.Silent.sounds)
        assertTrue(SoundMode.Vibrate.buzzes)
        assertFalse(SoundMode.Vibrate.sounds)
        assertTrue(SoundMode.Full.buzzes && SoundMode.Full.sounds)
    }

    @Test fun a_stored_number_that_means_nothing_is_full() {
        assertEquals(SoundMode.Vibrate, SoundMode.of(1))
        assertEquals(SoundMode.Full, SoundMode.of(7))
        assertEquals(SoundMode.Full, SoundMode.of(-1))
    }
}
