package com.itamapoke.wear.battle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeBattle : BattleCore {
    var prompt = false
    var battle = false
    var done = false
    var catching = false
    var menu = false
    var winning = false
    val performed = mutableListOf<BattleButton>()

    override fun promptActive() = prompt
    override fun open() = battle
    override fun resolved() = done
    override fun catchPending() = catching
    override fun attackMenu() = menu

    override fun perform(button: BattleButton) {
        performed += button
        when (button) {
            BattleButton.Fight -> { prompt = false; battle = true }
            BattleButton.Later -> prompt = false
            BattleButton.Attack -> menu = true
            BattleButton.CloseAttacks -> menu = false
            BattleButton.Quick, BattleButton.Heavy -> { menu = false; done = winning }
            BattleButton.Catch, BattleButton.Leave -> catching = false
            BattleButton.Run, BattleButton.Ok -> { battle = false; done = false }
            else -> Unit
        }
    }
}

class EncounterTest {
    private val core = FakeBattle()
    private val encounter = Encounter(core, stepPx = 40f)
    private var now = 10_000L

    /** Lets the screen settle, as a person would before pressing. */
    private fun settle() {
        encounter.sync(now)
        now += 1_000
    }

    private fun press() = encounter.press(now).also { encounter.sync(now) }

    private fun fighting() {
        core.battle = true
        settle()
    }

    @Test fun nothing_happening_is_no_screen() {
        settle()
        assertEquals(null, encounter.step)
        assertFalse(press())
    }

    @Test fun a_wild_prompt_starts_on_later_so_a_stray_press_does_not_fight() {
        core.prompt = true
        settle()
        assertTrue(press())
        assertEquals(listOf(BattleButton.Later), core.performed)
    }

    @Test fun the_bezel_reaches_fight() {
        core.prompt = true
        settle()
        encounter.rotate(-40f)
        press()
        assertEquals(listOf(BattleButton.Fight), core.performed)
    }

    @Test fun a_turn_is_attack_then_the_kind_of_attack() {
        fighting()
        assertEquals(BattleStep.Choose, encounter.step)
        press()
        assertEquals(BattleStep.Attack, encounter.step)
        now += 1_000
        press()
        assertEquals(listOf(BattleButton.Attack, BattleButton.Quick), core.performed)
        assertEquals(BattleStep.Choose, encounter.step)
    }

    @Test fun mashing_does_not_answer_the_next_screen() {
        fighting()
        press()
        now += 100
        assertTrue(press())  // swallowed, not passed on to the pet
        assertEquals(listOf(BattleButton.Attack), core.performed)
    }

    @Test fun the_focus_stays_on_a_move_that_can_be_repeated() {
        fighting()
        encounter.rotate(40f)
        press()
        now += 1_000
        press()
        assertEquals(listOf(BattleButton.Dodge, BattleButton.Dodge), core.performed)
    }

    @Test fun only_the_attack_menu_has_a_way_back_on_the_button() {
        fighting()
        assertFalse(encounter.nested)
        press()
        assertTrue(encounter.nested)
        encounter.back()
        encounter.sync(now)
        assertEquals(BattleStep.Choose, encounter.step)
    }

    @Test fun a_won_battle_offers_to_catch_first_and_then_ok() {
        fighting()
        core.done = true
        core.catching = true
        settle()
        assertEquals(BattleStep.Catch, encounter.step)
        press()
        now += 1_000
        assertEquals(BattleStep.Result, encounter.step)
        press()
        assertEquals(listOf(BattleButton.Catch, BattleButton.Ok), core.performed)
        assertEquals(null, encounter.step)
    }

    @Test fun the_press_after_closing_does_not_reach_the_pet() {
        fighting()
        core.done = true
        settle()
        press()
        now += 100
        assertTrue(press())
        now += 1_000
        encounter.sync(now)
        assertFalse(press())
    }

    @Test fun touching_a_button_does_what_it_says() {
        fighting()
        assertTrue(encounter.tap(354f, 387f, now))
        assertEquals(listOf(BattleButton.Rest), core.performed)
    }

    @Test fun touching_elsewhere_closes_the_attack_menu() {
        fighting()
        press()
        now += 1_000
        encounter.tap(233f, 200f, now)
        assertEquals(listOf(BattleButton.Attack, BattleButton.CloseAttacks), core.performed)
    }

    @Test fun an_idle_battle_lets_the_screen_dim() {
        fighting()
        assertTrue(encounter.awake(now))
        assertFalse(encounter.awake(now + 40_000))
    }

    @Test fun a_touch_already_on_its_way_does_not_answer_what_just_appeared() {
        core.prompt = true
        encounter.sync(now)
        assertTrue(encounter.tap(233f, 304f, now + 100))  // taken, and ignored
        assertEquals(emptyList<BattleButton>(), core.performed)
        encounter.tap(233f, 304f, now + 600)
        assertEquals(listOf(BattleButton.Fight), core.performed)
    }

    @Test fun later_is_the_answer_under_a_caressing_finger() {
        core.prompt = true
        settle()
        encounter.tap(233f, 250f, now)
        assertEquals(listOf(BattleButton.Later), core.performed)
    }

    @Test fun the_attack_menu_knows_it_has_just_opened() {
        fighting()
        press()
        assertTrue(encounter.settling(now + 100))
        assertFalse(encounter.settling(now + 600))
    }

    @Test fun a_result_reached_by_acting_is_reported_once() {
        fighting()
        core.winning = true
        press()
        now += 1_000
        assertFalse(encounter.takeOutcome())
        press()  // the blow that ends it
        assertEquals(BattleStep.Result, encounter.step)
        assertTrue(encounter.takeOutcome())
        assertFalse(encounter.takeOutcome())
    }

    @Test fun trying_to_catch_is_reported_again() {
        fighting()
        core.done = true
        core.catching = true
        settle()
        assertTrue(encounter.takeOutcome())
        press()
        assertTrue(encounter.takeOutcome())
    }

    @Test fun closing_a_battle_guards_what_is_under_it() {
        fighting()
        assertFalse(encounter.justClosed(now))
        core.done = true
        settle()
        press()
        assertTrue(encounter.justClosed(now + 100))
        assertFalse(encounter.justClosed(now + 600))
    }
}
