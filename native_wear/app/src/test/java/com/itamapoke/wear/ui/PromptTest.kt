package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test fun a_runaway_asks_too() {
        assertEquals(Command.Ask(Dialog.Runaway), idle(233f, 205f, Cta.Runaway))
        assertEquals(Command.Ask(Dialog.Runaway), confirm(Cta.Runaway))
    }

    @Test fun without_the_big_button_the_same_spot_pets() =
        assertEquals(Command.Caress, idle(233f, 204f, null))

    @Test fun the_button_presses_the_big_button_when_the_ring_is_on_it() {
        assertEquals(Command.Ask(Dialog.Evolve), confirm(Cta.Evolve))
        assertEquals(Command.None, confirm(null))
    }

    @Test fun evolving_is_the_top_answer() {
        assertEquals(Command.Accept, tap(233f, 222f, Dialog.Evolve))
        assertEquals(Command.Decline, tap(233f, 288f, Dialog.Evolve))
    }

    @Test fun losing_the_pet_is_never_where_the_finger_already_is() {
        // The big button and the pet are under the top answer: a second
        // touch there must keep the pet.
        for (d in listOf(Dialog.Farewell, Dialog.Release, Dialog.Runaway)) {
            assertEquals(Command.Decline, tap(233f, 222f, d))
            assertEquals(Command.Accept, tap(233f, 288f, d))
        }
    }

    @Test fun every_dialog_starts_on_its_safe_answer() {
        for (d in Dialog.values()) {
            assertEquals(Command.Decline, Taps.confirmDialog(d.safeRow, d))
        }
    }

    @Test fun only_goodbyes_start_a_ceremony() {
        assertFalse(Dialog.Evolve.startsCeremony(accept = true))
        for (d in listOf(Dialog.Farewell, Dialog.Release, Dialog.Runaway)) {
            assertTrue(d.startsCeremony(accept = true))
            assertFalse(d.startsCeremony(accept = false))
        }
    }

    @Test fun tapping_outside_closes_only_the_release_question() {
        assertEquals(Command.CloseMenu, tap(233f, 60f, Dialog.Release))
        assertEquals(Command.None, tap(233f, 60f, Dialog.Evolve))
        assertEquals(Command.None, tap(233f, 60f, Dialog.Farewell))
    }

    @Test fun the_button_picks_the_focused_dialog_answer() {
        assertEquals(Command.Accept, Taps.confirmDialog(0, Dialog.Evolve))
        assertEquals(Command.Decline, Taps.confirmDialog(1, Dialog.Evolve))
        assertEquals(Command.Accept, Taps.confirmDialog(1, Dialog.Release))
    }

    @Test fun decisions_leave_the_sound_to_the_core() {
        assertNull(soundFor(Command.Accept, sleeping = false))
        assertNull(soundFor(Command.Decline, sleeping = false))
        assertEquals(0, soundFor(Command.Ask(Dialog.Release), sleeping = false))
    }
}
