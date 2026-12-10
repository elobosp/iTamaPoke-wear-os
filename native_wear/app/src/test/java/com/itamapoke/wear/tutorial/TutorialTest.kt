package com.itamapoke.wear.tutorial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialTest {
    private var seen = false
    private val tutorial = Tutorial(seen = { seen }, markSeen = { seen = true }, stepPx = 40f)

    @Test fun it_opens_by_itself_only_until_it_has_been_seen() {
        tutorial.startIfUnseen()
        assertEquals(0, tutorial.page)
        assertFalse(seen)  // leaving now brings it back next time
        tutorial.skip()
        assertNull(tutorial.page)
        assertTrue(seen)
        tutorial.startIfUnseen()
        assertFalse(tutorial.open)
    }

    @Test fun next_walks_the_pages_and_closes_after_the_last() {
        tutorial.show()
        repeat(TIP_COUNT - 1) { tutorial.next() }
        assertEquals(TIP_COUNT - 1, tutorial.page)
        tutorial.next()
        assertFalse(tutorial.open)
        assertTrue(seen)
    }

    @Test fun swiping_and_the_bezel_stop_at_both_ends() {
        tutorial.show()
        tutorial.turn(-1)
        tutorial.rotate(-40f)
        assertEquals(0, tutorial.page)
        tutorial.rotate(40f)
        assertEquals(1, tutorial.page)
        repeat(10) { tutorial.turn(1) }
        tutorial.rotate(40f)
        assertEquals(TIP_COUNT - 1, tutorial.page)
        tutorial.rotate(-40f)
        assertEquals(TIP_COUNT - 2, tutorial.page)
    }

    @Test fun help_shows_it_again_from_the_start() {
        seen = true
        tutorial.show()
        assertEquals(0, tutorial.page)
    }

    @Test fun nothing_moves_a_closed_tutorial() {
        tutorial.next()
        tutorial.turn(1)
        tutorial.rotate(40f)
        assertNull(tutorial.page)
        assertFalse(seen)
    }
}
