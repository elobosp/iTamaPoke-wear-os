package com.itamapoke.wear.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun at(hour: Int, minute: Int = 0) = hour * 60 + minute

class NoticesTest {
    @Test fun nothing_to_warn_about_means_no_notice() {
        assertNull(noticeDelay(-1, egg = false, minuteOfDay = at(12)))
    }

    @Test fun care_is_never_asked_for_right_after_leaving() {
        assertEquals(15, noticeDelay(0, egg = false, minuteOfDay = at(12)))
        assertEquals(15, noticeDelay(2, egg = false, minuteOfDay = at(12)))
        assertEquals(28, noticeDelay(28, egg = false, minuteOfDay = at(12)))
    }

    @Test fun an_egg_is_announced_when_it_hatches() {
        assertEquals(2, noticeDelay(2, egg = true, minuteOfDay = at(12)))
    }

    @Test fun the_night_is_quiet_until_eight() {
        // 21:50 + 30 min would ring at 22:20.
        assertEquals(10 * 60 + 10, noticeDelay(30, egg = false, minuteOfDay = at(21, 50)))
        assertEquals(5 * 60, noticeDelay(20, egg = false, minuteOfDay = at(3)))
        assertEquals(30, noticeDelay(30, egg = false, minuteOfDay = at(7, 30)))
        assertEquals(29, noticeDelay(29, egg = false, minuteOfDay = at(21, 30)))
    }

    @Test fun every_language_has_both_texts() {
        for (language in 0..7) {
            assertNotEquals(noticeText(language, egg = true), noticeText(language, egg = false))
        }
        assertEquals(noticeText(1, egg = false), noticeText(99, egg = false))
    }

    @Test fun a_notice_the_system_held_back_is_not_shown_at_night() {
        assertEquals(0, quietDelay(at(21, 59)))
        assertEquals(9 * 60, quietDelay(at(23)))
        assertEquals(60, quietDelay(at(7)))
        assertEquals(0, quietDelay(at(8)))
    }
}
