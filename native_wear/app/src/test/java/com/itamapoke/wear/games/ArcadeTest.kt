package com.itamapoke.wear.games

import com.itamapoke.wear.ui.FocusRing
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArcadeTest {
    private val reported = mutableListOf<Pair<GameKind, Int>>()
    private val arcade = Arcade(
        random = Random(1),
        effectPct = { _, _ -> 50 },
        report = { kind, score -> reported += kind to score; Outcome(false) },
        stepPx = 40f,
    )

    private fun open(clicks: Int = 0) = arcade.apply {
        openMenu()
        repeat(clicks) { rotate(40f) }
    }

    @Test fun the_button_starts_the_game_the_bezel_points_at() {
        open(clicks = 2).press(0)
        assertTrue(arcade.game is MemoGame)
    }

    @Test fun tapping_a_tile_starts_it_and_tapping_outside_leaves() {
        open().tap(300f, 170f, 0)
        assertTrue(arcade.game is CatchGame)
        arcade.back()
        arcade.tap(233f, 40f, 0)
        assertFalse(arcade.open)
    }

    @Test fun back_goes_from_a_game_to_the_menu_and_then_out() {
        open().press(0)
        arcade.back()
        assertTrue(arcade.open)
        assertNull(arcade.game)
        arcade.back()
        assertFalse(arcade.open)
    }

    @Test fun a_press_waits_for_a_double_one_where_it_has_nothing_else_to_do() {
        assertTrue(open().nested)           // menu
        arcade.press(0)
        assertTrue(arcade.nested)           // ball: touch game
        arcade.back()
        open(clicks = 2).press(0)
        assertFalse(arcade.nested)          // memo: the button is the pad
    }

    @Test fun abandoning_a_game_records_nothing() {
        open().press(0)
        arcade.back()
        assertTrue(reported.isEmpty())
    }

    @Test fun in_the_quiz_the_button_answers_the_focused_row() {
        open(clicks = 4).press(0)
        val quiz = arcade.game as TypeGame
        repeat(quiz.correct) { arcade.rotate(40f) }
        assertEquals(Sfx.effective, arcade.press(100))
        assertEquals(1, quiz.score)
    }

    @Test fun in_memo_the_bezel_walks_the_pads_clockwise() {
        open(clicks = 2).press(0)
        assertEquals(0, arcade.focusedPad)
        arcade.rotate(40f)
        assertEquals(1, arcade.focusedPad)
        arcade.rotate(40f)
        assertEquals(3, arcade.focusedPad)
        arcade.rotate(40f)
        assertEquals(2, arcade.focusedPad)
    }

    @Test fun a_finished_game_returns_to_the_pet_on_its_own_or_by_the_button() {
        open(clicks = 1).press(0)
        arcade.tick(CATCH_MS, 50)
        assertEquals(listOf(GameKind.Catch to 0), reported)
        // A double press on the result card must not spill onto the pet.
        assertTrue(arcade.nested)
        arcade.press(CATCH_MS + 800)
        assertFalse(arcade.open)
        open(clicks = 1).press(0)
        arcade.tick(CATCH_MS, 50)
        arcade.tick(CATCH_MS + 4_000, 50)
        assertFalse(arcade.open)
    }

    @Test fun a_late_press_never_starts_a_game_from_a_closed_menu() {
        arcade.press(0)
        assertNull(arcade.game)
        assertFalse(arcade.open)
    }

    @Test fun an_abandoned_game_lets_the_screen_dim() {
        open(clicks = 2).press(1_000)     // memo waits for ever
        assertTrue(arcade.awake(2_000))
        assertFalse(arcade.awake(31_001))
        arcade.rotate(40f)
        arcade.tick(40_000, 50)
        assertTrue(arcade.awake(40_050))
    }

    @Test fun in_the_menu_the_screen_may_dim() = assertFalse(open().awake(0))

    @Test fun the_result_card_keeps_the_screen_on() {
        open(clicks = 1).press(0)
        arcade.tick(CATCH_MS, 50)
        // Nobody has touched it for longer than a running game waits.
        assertTrue(arcade.awake(31_000))
    }

    @Test fun the_sack_counts_hits_for_ten_seconds() {
        var reported = -1
        val arcade = Arcade(Random(1), { _, _ -> 100 }, { kind, score ->
            assertEquals(GameKind.Sack, kind)
            reported = score
            Outcome(newHigh = true, gain = 3)
        }, 40f)
        arcade.startSack(0)
        arcade.tap(233f, 200f, 100)
        arcade.tap(100f, 300f, 200)
        arcade.tick(9_999, 50)
        assertFalse(arcade.game!!.over)
        arcade.tick(10_000, 50)
        assertTrue(arcade.game!!.over)
        assertEquals(2, reported)
        arcade.tap(233f, 200f, 10_800)  // the result card closes
        assertFalse(arcade.open)
    }

    @Test fun the_sack_is_not_a_tile_of_the_play_menu() {
        assertFalse(GameKind.Sack in GameKind.menu)
    }

    @Test fun backing_out_of_the_sack_leaves_the_games() {
        arcade.startSack(0)
        arcade.back()
        assertFalse(arcade.open)
        assertTrue(reported.isEmpty())
    }

    private fun finishedCatch() {
        open(clicks = 1).press(0)
        arcade.tick(CATCH_MS, 50)
    }

    @Test fun a_hand_still_playing_does_not_close_the_result_card() {
        finishedCatch()
        for (late in 100L..2_800L step 300) arcade.tap(233f, 200f, CATCH_MS + late)
        arcade.press(CATCH_MS + 3_000)
        assertTrue(arcade.open)
        arcade.tap(233f, 200f, CATCH_MS + 3_800)  // after a pause
        assertFalse(arcade.open)
    }

    @Test fun input_after_the_card_goes_does_not_reach_what_is_under_it() {
        finishedCatch()
        arcade.tap(233f, 200f, CATCH_MS + 800)
        assertTrue(arcade.swallow(CATCH_MS + 900))
        assertTrue(arcade.swallow(CATCH_MS + 1_500))  // still at it
        assertFalse(arcade.swallow(CATCH_MS + 2_300))
    }

    @Test fun a_card_that_leaves_on_its_own_is_guarded_too() {
        finishedCatch()
        arcade.tick(CATCH_MS + 4_000, 50)
        assertFalse(arcade.open)
        assertTrue(arcade.swallow(CATCH_MS + 4_100))
    }

    @Test fun leaving_on_purpose_guards_nothing() {
        arcade.startSack(0)
        arcade.back()
        assertFalse(arcade.swallow(100))
    }

    @Test fun a_game_waits_while_the_screen_is_dimmed() {
        open(clicks = 1).press(0)  // catch: twenty seconds
        arcade.doze(5_000)
        arcade.doze(20_000)        // further refreshes change nothing
        arcade.wake(35_000)
        arcade.tick(35_050, 50)
        assertFalse(arcade.game!!.over)
        assertEquals(5_050L, arcade.clock(35_050))
        arcade.tick(30_000 + CATCH_MS, 50)
        assertTrue(arcade.game!!.over)
    }

    @Test fun waking_without_having_dozed_moves_nothing() {
        arcade.wake(9_000)
        assertEquals(9_000L, arcade.clock(9_000))
    }
}
