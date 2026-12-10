package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AmbientTest {
    @Test fun only_low_bars_ask_for_attention() {
        assertEquals(listOf(0, 3), lowBars(listOf(24, 25, 90, 0), sleeping = false))
        assertEquals(emptyList<Int>(), lowBars(listOf(100, 50, 25, 30), sleeping = false))
    }

    @Test fun a_sleeping_pet_is_left_alone() {
        assertEquals(emptyList<Int>(), lowBars(listOf(0, 0, 0, 0), sleeping = true))
    }

    @Test fun the_picture_moves_a_little_at_every_refresh() {
        for (tick in 0..40) {
            val (x, y) = burnShift(tick)
            assertTrue(abs(x) <= 8f && abs(y) <= 8f)
            assertNotEquals(burnShift(tick), burnShift(tick + 1))
        }
    }

    @Test fun each_refresh_is_counted_until_the_watch_wakes() {
        val ambient = AmbientState()
        assertFalse(ambient.on)
        ambient.enter(burnInProtection = true)
        val first = ambient.tick
        assertTrue(ambient.on && ambient.burnIn)
        ambient.update()
        assertEquals(first + 1, ambient.tick)
        ambient.exit()
        assertFalse(ambient.on)
    }
}
