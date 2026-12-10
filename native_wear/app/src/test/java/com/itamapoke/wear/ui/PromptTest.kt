package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromptTest {
    private fun tap(x: Float, y: Float, d: Dialog) = Taps.dialog(x, y, d)
    private fun idle(x: Float, y: Float, cta: Cta?) =
        Taps.idle(x, y, isEgg = false, sleeping = false, feedOpen = false, cta = cta)
    private fun confirm(cta: Cta?) = Taps.confirm(
        isEgg = false, sleeping = false, feedOpen = false, focused = null, focusedFood = 0, cta = cta,
    )

    @Test fun evolving_comes_before_running_away_and_that_before_farewell() {
        assertEquals(Cta.Evolve, ctaFor(wantsEvolve = true, canRunaway = true, wantsFarewell = true))
        assertEquals(Cta.Runaway, ctaFor(false, canRunaway = true, wantsFarewell = true))
        assertEquals(Cta.Farewell, ctaFor(false, false, wantsFarewell = true))
        assertNull(ctaFor(false, false, false))
    }

    @Test fun the_big_button_asks_before_evolving_or_saying_goodbye() {
        assertEquals(Command.Ask(Dialog.Evolve), idle(233f, 204f, Cta.Evolve))
        assertEquals(Command.Ask(Dialog.Farewell), idle(40f, 205f, Cta.Farewell))
    }

    @Test fun a_runaway_leaves_at_once() =
        assertEquals(Command.Runaway, idle(233f, 205f, Cta.Runaway))

    @Test fun without_the_big_button_the_same_spot_pets() =
        assertEquals(Command.Caress, idle(233f, 204f, null))

    @Test fun the_button_presses_the_big_button_when_the_ring_is_on_it() {
        assertEquals(Command.Ask(Dialog.Evolve), confirm(Cta.Evolve))
        assertEquals(Command.None, confirm(null))
    }

    @Test fun dialog_buttons_accept_and_decline() {
        for (d in Dialog.values()) {
            assertEquals(Command.Accept, tap(233f, 222f, d))
            assertEquals(Command.Decline, tap(233f, 288f, d))
        }
    }

    @Test fun tapping_outside_closes_only_the_release_question() {
        assertEquals(Command.CloseMenu, tap(233f, 60f, Dialog.Release))
        assertEquals(Command.None, tap(233f, 60f, Dialog.Evolve))
        assertEquals(Command.None, tap(233f, 60f, Dialog.Farewell))
    }

    @Test fun the_button_picks_the_focused_dialog_answer() {
        assertEquals(Command.Accept, Taps.confirmDialog(0))
        assertEquals(Command.Decline, Taps.confirmDialog(1))
    }

    @Test fun decisions_leave_the_sound_to_the_core() {
        assertNull(soundFor(Command.Accept, sleeping = false))
        assertNull(soundFor(Command.Decline, sleeping = false))
        assertNull(soundFor(Command.Runaway, sleeping = false))
        assertEquals(0, soundFor(Command.Ask(Dialog.Release), sleeping = false))
    }
}
