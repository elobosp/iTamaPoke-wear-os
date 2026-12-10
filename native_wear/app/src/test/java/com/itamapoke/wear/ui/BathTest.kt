package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BathTest {
    private val bath = Bath { 0 }

    @Test fun the_suds_last_three_seconds_and_wash_once() {
        assertTrue(bath.start(1_000, 233f))
        assertFalse(bath.finished(4_000))
        assertTrue(bath.finished(4_001))
        assertFalse(bath.finished(4_002))
    }

    @Test fun a_second_clean_while_washing_does_nothing() {
        bath.start(1_000, 233f)
        assertFalse(bath.start(2_000, 233f))
        assertTrue(bath.finished(4_001))
    }

    @Test fun bubbles_form_around_the_pet() {
        bath.start(0, 200f)
        assertEquals(14, bath.bubbles.size)
        assertEquals(130f, bath.bubbles[0].x, 0f)
        assertEquals(1_000L, bath.remaining(2_000))
        assertEquals(0L, bath.remaining(9_000))
    }

    @Test fun without_a_bath_nothing_finishes() = assertFalse(bath.finished(10_000))

    @Test fun leaving_finishes_a_bath_once() {
        val bath = Bath { 0 }
        assertFalse(bath.flush())
        bath.start(0, 233f)
        assertTrue(bath.flush())
        assertFalse(bath.flush())
        assertFalse(bath.finished(BATH_MS + 1))
    }
}
