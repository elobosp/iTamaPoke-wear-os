package com.itamapoke.wear.panel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrimNameTest {
    @Test fun short_names_pass_and_blanks_are_dropped() {
        assertEquals("Pepe", trimName("  Pepe \n", 15))
        assertEquals("", trimName("   ", 15))
    }

    @Test fun a_long_name_is_cut_to_the_bytes_the_core_keeps() {
        assertEquals("ABCDEFGHIJK", trimName("ABCDEFGHIJKLMNOP", 15))  // 11 letters at most
        assertEquals("ABCDE", trimName("ABCDEFGH", 5))
    }

    @Test fun a_letter_is_never_cut_in_half() {
        assertEquals("ññ", trimName("ñññ", 5))   // 2 bytes each
        assertEquals("가", trimName("가나", 5))    // 3 bytes each
        assertEquals("ab", trimName("ab😀", 5))
    }

    // The bridge passes strings in a UTF-8 that spells these differently.
    @Test fun characters_beyond_the_basic_plane_are_left_out() {
        assertEquals("ab", trimName("a😀b", 15))
    }

    @Test fun a_name_with_nothing_usable_keeps_the_old_one() {
        assertNull(typedNickname("\uD83D\uDE00\uD83D\uDE00", 15))
        assertEquals("", typedNickname("   ", 15))  // asking for no nickname
        assertEquals("ab", typedNickname("ab\uD83D\uDE00", 15))
    }

    // The core marks a shiny with a leading star.
    @Test fun a_star_cannot_open_a_name() {
        assertEquals("Pepe*", trimName("** Pepe*", 15))
        assertNull(typedNickname("*", 15))
    }
}
