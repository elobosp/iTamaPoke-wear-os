package com.itamapoke.wear.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Records what Game asks of the native core, in order. */
private class RecordingCore : PetCore {
    val calls = mutableListOf<String>()
    var state = byteArrayOf(7, 7)
    var inCeremony = false
    override fun ceremony() = inCeremony
    override fun seed(seed: Int) { calls += "seed" }
    override fun importState(data: ByteArray) { calls += "import"; state = data }
    override fun exportState(): ByteArray { calls += "export"; return state }
    override fun tick(nowMs: Int) { calls += "tick:$nowMs" }
    override fun resume(nowMs: Int) { calls += "resume:$nowMs" }
    override fun setClock(nowMs: Int) { calls += "clock:$nowMs" }
}

class GameTest {
    @get:Rule val tmp = TemporaryFolder()
    private val core = RecordingCore()
    private fun game() = Game(SaveStore(tmp.root), core)

    @Test fun start_imports_the_save_before_the_first_tick() {
        SaveStore(tmp.root).write(byteArrayOf(1))
        game().start(1000)
        assertEquals(listOf("seed", "import", "resume:1000", "tick:1000"), core.calls)
    }

    @Test fun start_without_a_save_imports_nothing() {
        game().start(1000)
        assertEquals(listOf("seed", "resume:1000", "tick:1000"), core.calls)
    }

    @Test fun start_says_whether_there_was_nothing_to_load() {
        assertEquals(true, game().start(0))
        SaveStore(tmp.root).write(byteArrayOf(1))
        val g = game()
        assertEquals(false, g.start(0))
        assertEquals(false, g.start(0))
    }

    @Test fun save_before_start_keeps_the_stored_save() {
        SaveStore(tmp.root).write(byteArrayOf(1))
        game().saveNow(0)
        assertArrayEquals(byteArrayOf(1), SaveStore(tmp.root).read())
        assertEquals(emptyList<String>(), core.calls)
    }

    @Test fun frames_autosave_every_15_seconds() {
        val g = game()
        g.start(0)
        g.frame(14_999)
        assertEquals(0, core.calls.count { it == "export" })
        g.frame(15_000)
        g.frame(15_001)
        assertEquals(1, core.calls.count { it == "export" })
        g.frame(30_000)
        assertEquals(2, core.calls.count { it == "export" })
    }

    @Test fun a_frozen_frame_does_not_tick() {
        val g = game()
        g.start(0)
        core.calls.clear()
        g.frame(100, frozen = true)
        // It stores the pet as the dialog opens, but runs no time.
        assertEquals(listOf("export"), core.calls)
    }

    @Test fun pause_saves() {
        val g = game()
        g.start(0)
        core.state = byteArrayOf(9)
        g.pause(0)
        assertArrayEquals(byteArrayOf(9), SaveStore(tmp.root).read())
    }

    @Test fun a_frame_after_a_long_gap_resumes_before_ticking_and_saving() {
        val g = game()
        g.start(0)
        core.calls.clear()
        g.frame(200_000)
        assertEquals(listOf("resume:200000", "tick:200000", "export"), core.calls)
    }

    @Test fun short_gaps_are_ordinary_play() {
        val g = game()
        g.start(0)
        core.calls.clear()
        g.frame(50)
        g.frame(119_000)
        assertEquals(0, core.calls.count { it.startsWith("resume") })
    }

    @Test fun saving_after_a_long_gap_catches_up_first() {
        // Export stamps "current as of now": without catching up first the
        // time away would be lost.
        val g = game()
        g.start(0)
        core.calls.clear()
        g.pause(500_000)
        assertEquals(listOf("resume:500000", "export"), core.calls)
    }

    @Test fun a_decision_after_a_frozen_dialog_sets_the_clock_first() {
        val g = game()
        g.start(0)
        g.frame(30_000, frozen = true)
        core.calls.clear()
        g.act(30_000) { core.calls += "evolve" }
        assertEquals(listOf("clock:30000", "evolve"), core.calls)
    }

    @Test fun a_decision_after_a_long_absence_applies_it_before_not_after() {
        // Resuming reloads the pet and cancels any ceremony, so it cannot
        // come after the decision.
        val g = game()
        g.start(0)
        core.calls.clear()
        g.act(500_000) { core.calls += "farewell" }
        g.frame(500_050)
        assertEquals(listOf("resume:500000", "clock:500000", "farewell"), core.calls.take(3))
        assertEquals(1, core.calls.count { it.startsWith("resume") })
    }

    @Test fun an_answer_with_no_ceremony_is_applied_before_the_time_away() {
        // Replaying the minutes first would wear the bars and refuse to evolve.
        val g = game()
        g.start(0)
        g.frame(30_000, frozen = true)
        core.calls.clear()
        g.act(500_000, awayFirst = false) { core.calls += "evolve" }
        assertEquals(listOf("clock:500000", "evolve", "resume:500000"), core.calls)
    }

    @Test fun nothing_is_stamped_while_a_decision_is_pending() {
        // Going to the background must not apply the time the dialog froze.
        val g = game()
        g.start(0)
        core.calls.clear()
        g.frame(30_000, frozen = true)
        g.frame(30_050, frozen = true)
        assertEquals(listOf("export"), core.calls)  // once, as the dialog opens
        core.calls.clear()
        g.pause(500_000)
        assertEquals(emptyList<String>(), core.calls)
        g.frame(500_050)
        g.pause(500_100)
        assertTrue("export" in core.calls)
    }

    @Test fun start_twice_loads_only_once() {
        val g = game()
        g.start(0)
        g.start(5000)
        assertEquals(1, core.calls.count { it == "seed" })
    }

    @Test fun a_failed_write_keeps_the_game_running() {
        val g = Game(SaveStore(tmp.newFile("not-a-folder")), core)
        g.start(0)
        g.saveNow(1_000)
        g.frame(20_000)
    }

    @Test fun time_away_waits_for_a_ceremony_to_end() {
        val g = game()
        g.start(0)
        core.inCeremony = true
        core.calls.clear()
        g.frame(200_000)
        assertEquals(listOf("tick:200000"), core.calls.filter { it != "export" })
        core.inCeremony = false
        core.calls.clear()
        g.frame(200_100)
        assertEquals("resume:200100", core.calls.first())
    }

    @Test fun a_dimmed_pet_lives_by_the_closed_app_rules() {
        val g = game()
        g.start(0)
        core.calls.clear()
        g.doze(60_000)
        g.doze(124_999)  // the core drops anything short of two minutes
        assertEquals(emptyList<String>(), core.calls)
        g.doze(125_000)
        assertEquals(listOf("resume:125000", "tick:125000", "export"), core.calls)
        core.calls.clear()
        g.doze(180_000)  // counting starts again
        assertEquals(emptyList<String>(), core.calls)
    }

    @Test fun a_dimmed_dialog_still_holds_time() {
        val g = game()
        g.start(0)
        g.frame(100, frozen = true)  // the dialog is up before the screen dims
        core.calls.clear()
        g.doze(200_000, frozen = true)
        assertEquals(emptyList<String>(), core.calls)
    }
}
