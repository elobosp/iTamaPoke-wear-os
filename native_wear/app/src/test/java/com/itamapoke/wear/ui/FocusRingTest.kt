package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusRingTest {
    @Test fun losing_a_slot_never_leaves_the_ring_pointing_nowhere() {
        val ring = FocusRing(5, 40f)
        ring.index = 4
        ring.resize(4)
        assertEquals(0, ring.index)
        ring.resize(5)
        assertEquals(0, ring.index)
        ring.onRotary(-40f)
        assertEquals(4, ring.index)
    }

    private fun ring() = FocusRing(count = 4, stepPx = 40f)

    @Test fun small_deltas_accumulate_to_one_step() {
        val r = ring()
        assertEquals(0, r.onRotary(15f))
        assertEquals(0, r.onRotary(15f))
        assertEquals(1, r.onRotary(15f))
        assertEquals(1, r.index)
    }

    @Test fun positive_moves_forward_negative_backward() {
        val r = ring()
        r.onRotary(80f)
        assertEquals(2, r.index)
        assertEquals(-1, r.onRotary(-40f))
        assertEquals(1, r.index)
    }

    @Test fun wraps_both_directions() {
        val r = ring()
        r.onRotary(-40f)
        assertEquals(3, r.index)
        r.onRotary(40f)
        assertEquals(0, r.index)
    }

    @Test fun burst_is_capped_at_count_steps() {
        val r = ring()
        r.onRotary(40f)
        assertEquals(4, r.onRotary(10_000f))
        assertEquals(1, r.index)
        // The rest of the burst is dropped, not replayed on the next event.
        assertEquals(0, r.onRotary(1f))
    }

    @Test fun negative_burst_capped_too() {
        val r = ring()
        assertEquals(-4, r.onRotary(-10_000f))
        assertEquals(0, r.index)
        assertEquals(0, r.onRotary(-1f))
    }

    @Test fun zero_delta_is_noop() {
        val r = ring()
        assertEquals(0, r.onRotary(0f))
        assertEquals(0, r.index)
    }

    @Test fun residue_is_kept_between_calls() {
        val r = ring()
        assertEquals(1, r.onRotary(70f))   // 30 left over
        assertEquals(1, r.onRotary(10f))
        assertEquals(2, r.index)
    }

    @Test fun reset_forgets_focus_and_residue() {
        val r = ring()
        r.onRotary(70f)
        r.reset()
        assertEquals(0, r.index)
        assertEquals(0, r.onRotary(10f))
    }
}
