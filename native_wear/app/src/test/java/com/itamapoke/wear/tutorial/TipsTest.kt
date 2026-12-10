package com.itamapoke.wear.tutorial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TipsTest {
    @Test fun every_language_has_every_page_and_it_fits() {
        for (language in 0..7) {
            // Hangul is full width: fewer fit.
            val widest = if (language == 6) 12 else 18
            val tips = tips(language)
            assertEquals(TIP_COUNT, tips.size)
            for (tip in tips) {
                assertTrue("$language ${tip.title}", tip.title.length in 1..12)
                assertTrue("$language ${tip.title}", tip.lines.size in 1..4)
                for (line in tip.lines) assertTrue("$language $line", line.length <= widest)
            }
        }
    }

    @Test fun korean_is_in_korean_and_korean_dex_names_read_english() {
        assertNotEquals(tips(1)[0].title, tips(6)[0].title)
        assertEquals(tips(1)[0].title, tips(7)[0].title)
        assertNotEquals(tips(1)[0].title, tips(0)[0].title)
    }
}
