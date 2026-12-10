package com.itamapoke.wear.games

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniGamesTest {
    private val reported = mutableListOf<Int>()
    private val report = { score: Int -> reported += score; Outcome(newHigh = true, gain = 2) }

    // --- ball ---
    private fun ball() = BallGame(Random(1), report).apply { start(0) }

    @Test fun kicking_the_ball_scores_and_sends_it_up() {
        val g = ball()
        assertEquals(Sfx.bounce, g.tap(g.ballX, g.ballY, 100))
        assertEquals(1, g.score)
        assertTrue(g.vy < 0)
    }

    @Test fun a_kick_far_from_the_ball_does_nothing() {
        val g = ball()
        assertNull(g.tap(g.ballX + 80, g.ballY, 100))
        assertEquals(0, g.score)
    }

    @Test fun three_dropped_balls_end_it_and_report_once() {
        val g = ball()
        var t = 0L
        while (!g.over && t < 60_000) { t += 50; g.step(t, 50) }
        assertEquals(3, g.misses)
        g.step(t + 50, 50)
        assertEquals(listOf(0), reported)
        assertFalse(g.done(t + 100))
        assertTrue(g.done(t + 4_000))
    }

    // --- catch ---
    private fun catch_() = CatchGame(Random(1), report).apply { start(0) }

    @Test fun catching_the_target_scores_and_moves_it() {
        val g = catch_()
        val x = g.targetX
        assertEquals(Sfx.catchOk, g.tap(g.targetX, g.targetY, 100))
        assertEquals(1, g.score)
        assertTrue(x != g.targetX || g.targetUntil > 980)
    }

    @Test fun three_misses_end_the_catch() {
        val g = catch_()
        repeat(3) { assertEquals(Sfx.catchFail, g.tap(0f, 0f, 100)) }
        assertTrue(g.over)
        assertNull(g.tap(g.targetX, g.targetY, 200))
        assertEquals(listOf(0), reported)
    }

    @Test fun a_target_left_alone_counts_as_a_miss() {
        val g = catch_()
        g.step(980, 50)
        assertEquals(1, g.misses)
    }

    @Test fun the_catch_ends_after_twenty_seconds() {
        val g = catch_()
        g.step(20_000, 50)
        assertTrue(g.over)
    }

    // --- memo ---
    private fun memo() = MemoGame(Random(1), report).apply { start(0) }

    /** Runs the playback; returns the time the player may answer. */
    private fun watch(g: MemoGame, from: Long): Long {
        var t = from
        while (g.showing) { t += 10; g.step(t, 10) }
        return t + 520
    }

    private fun pad(i: Int) = MemoGame.padX[i] to MemoGame.padY[i]

    @Test fun nothing_can_be_answered_while_the_sequence_plays() {
        val g = memo()
        val (x, y) = pad(0)
        assertNull(g.tap(x, y, 100))
    }

    @Test fun repeating_the_sequence_starts_a_longer_round() {
        val g = memo()
        val t = watch(g, 0)
        val (x, y) = pad(g.sequence[0])
        assertEquals(Sfx.memoPad + g.sequence[0], g.tap(x, y, t))
        assertEquals(1, g.score)
        assertEquals(2, g.sequence.size)
        assertTrue(g.showing)
    }

    @Test fun a_wrong_pad_shows_the_right_one_then_ends() {
        val g = memo()
        val t = watch(g, 0)
        val right = g.sequence[0]
        val (x, y) = pad((right + 1) % 4)
        g.tap(x, y, t)
        assertEquals(right, g.hintPad)
        assertFalse(g.over)
        g.step(t + 620, 50)
        assertTrue(g.over)
        assertEquals(listOf(0), reported)
        assertEquals(2, g.outcome!!.gain)
    }

    @Test fun the_playback_sounds_each_pad() {
        val g = memo()
        assertEquals(Sfx.memoPad + g.sequence[0], g.step(400, 50))
    }

    // --- clean ---
    private fun clean() = CleanGame(Random(1), report).apply { start(0) }

    @Test fun scrubbing_a_spot_removes_it() {
        val g = clean()
        val spot = g.spots.indexOfFirst { it != null }
        val s = g.spots[spot]!!
        assertEquals(Sfx.ok, g.tap(s.first, s.second, 100))
        assertNull(g.spots[spot])
        assertEquals(1, g.score)
    }

    @Test fun scrubbing_nothing_is_a_miss_and_three_end_it() {
        val g = clean()
        repeat(3) { assertEquals(Sfx.bad, g.tap(0f, 0f, 100)) }
        assertTrue(g.over)
    }

    @Test fun more_dirt_appears_up_to_four_spots() {
        val g = clean()
        for (t in 0L..5_000L step 100) g.step(t, 100)
        assertEquals(4, g.spots.count { it != null })
        g.step(18_000, 100)
        assertTrue(g.over)
    }

    // --- type ---
    private val effect = { attacker: Int, _: Int -> if (attacker % 2 == 0) 200 else 50 }
    private fun type() = TypeGame(Random(1), effect, report).apply { start(0) }

    @Test fun only_the_right_answer_is_super_effective() {
        val g = type()
        repeat(40) {
            assertEquals(3, g.choices.distinct().size)
            g.choices.forEachIndexed { i, c ->
                if (i != g.correct) assertTrue(effect(c, g.enemy) <= 100)
            }
            g.answer(g.correct, 100)
        }
        assertEquals(40, g.score)
    }

    @Test fun three_wrong_answers_or_timeouts_end_the_quiz() {
        val g = type()
        assertEquals(Sfx.weak, g.answer((g.correct + 1) % 3, 100))
        g.step(4_200, 50)
        g.step(8_400, 50)
        assertTrue(g.over)
        assertEquals(listOf(0), reported)
    }

    @Test fun a_tap_picks_the_row_it_lands_on() {
        val g = type()
        assertNull(g.tap(233f, 60f, 100))
        g.tap(233f, TypeGame.rowTop(g.correct) + 20, 100)
        assertEquals(1, g.score)
    }
}
