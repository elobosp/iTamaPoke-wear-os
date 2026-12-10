package com.itamapoke.wear.game

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageTest {
    @Test fun watch_language_picks_the_core_language() {
        assertEquals(0, coreLanguageFor("es"))
        assertEquals(2, coreLanguageFor("fr"))
        assertEquals(6, coreLanguageFor("ko"))
        assertEquals(1, coreLanguageFor("en"))
        assertEquals(1, coreLanguageFor("ja"))
    }
}
