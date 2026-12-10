package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun rgb565_known_values() {
        // Literals computed with web/main.js's rgb565().
        assertEquals(0xFFF7EFE6.toInt(), rgb565ToArgb(0xF77C))
        assertEquals(0xFF292831.toInt(), rgb565ToArgb(0x2946))
        assertEquals(0xFFDED2BD.toInt(), rgb565ToArgb(0xDE97))
        assertEquals(0xFFFFFFFF.toInt(), rgb565ToArgb(0xFFFF))
        assertEquals(0xFF000000.toInt(), rgb565ToArgb(0x0000))
    }

    @Test fun contrast_black_white_is_21() {
        assertEquals(21.0, contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        assertEquals(21.0, contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt()), 0.01)
    }

    @Test fun contrast_matches_the_measured_original_hint() {
        assertEquals(1.31, contrastRatio(Palette.track, Palette.bgDay), 0.01)
    }

    @Test fun every_text_role_meets_4_5_day_and_night() {
        val failures = mutableListOf<String>()
        for (role in TextRole.values()) {
            for (night in listOf(false, true)) {
                val needed = if (Layout.textSize(role) >= 28f) 3.0 else 4.5
                val got = contrastRatio(Palette.text(role, night), Palette.background(role, night))
                if (got < needed) failures += "$role night=$night %.2f < $needed".format(got)
            }
        }
        assertTrue(failures.joinToString(), failures.isEmpty())
    }

    @Test fun every_button_tone_is_readable() {
        for (tone in Tone.values()) {
            val got = contrastRatio(tone.text, tone.fill)
            assertTrue("$tone %.2f".format(got), got >= 4.5)
        }
    }

    @Test fun no_text_is_under_22_units() {
        for (role in TextRole.values()) {
            assertTrue("$role", Layout.textSize(role) >= Layout.minTextUnits)
        }
        assertEquals(22f, Layout.minTextUnits, 0f)
    }
}
