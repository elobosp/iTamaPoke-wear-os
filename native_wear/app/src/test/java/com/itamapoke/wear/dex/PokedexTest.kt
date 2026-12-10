package com.itamapoke.wear.dex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokedexTest {
    private val raised = mutableSetOf(2, 5)
    private val caught = mutableSetOf(5, 9)
    private val dex = Pokedex(10, { it in raised }, { it in caught }, stepPx = 40f)
        .apply { open() }

    private fun turn(slots: Int) = dex.rotate(40f * slots)

    @Test fun it_opens_on_the_first_species() {
        assertEquals(1, dex.selected)
        assertEquals(1, dex.dexAt(dex.selected))
        assertEquals(10, dex.entries.size)
    }

    @Test fun the_slot_above_the_list_is_the_filter() {
        turn(-1)
        assertEquals(0, dex.selected)
        assertNull(dex.press())
        assertEquals(DexFilter.Raised, dex.filter)
        assertEquals(listOf(2, 5), dex.entries)
        assertEquals(0, dex.selected)  // stays on the filter to cycle again
        dex.press()
        assertEquals(listOf(5, 9), dex.entries)
        dex.press()
        assertEquals(DexFilter.All, dex.filter)
    }

    @Test fun the_button_opens_the_selected_species() {
        turn(2)
        dex.press()
        assertEquals(3, dex.detail)
        assertEquals(0, dex.page)
    }

    @Test fun in_the_detail_the_button_cries_only_for_a_known_species() {
        dex.openDetail(2)
        assertEquals(2, dex.press())
        dex.back()
        dex.openDetail(3)
        assertNull(dex.press())
    }

    @Test fun the_bezel_turns_between_portrait_and_text() {
        dex.openDetail(2)
        turn(1)
        assertEquals(1, dex.page)
        turn(3)
        assertEquals(1, dex.page)
        assertNull(dex.press())  // the button comes back to the portrait
        assertEquals(0, dex.page)
    }

    @Test fun back_goes_detail_list_idle_and_keeps_the_place() {
        turn(4)
        dex.press()
        dex.back()
        assertNull(dex.detail)
        assertEquals(5, dex.selected)
        assertTrue(dex.isOpen)
        dex.back()
        assertFalse(dex.isOpen)
    }

    @Test fun a_filter_with_nothing_leaves_only_the_filter() {
        raised.clear()
        turn(-1)
        dex.press()
        assertTrue(dex.entries.isEmpty())
        turn(5)
        assertEquals(0, dex.selected)
        assertNull(dex.dexAt(dex.selected))
    }

    @Test fun a_finger_scroll_moves_the_selection() {
        dex.select(7)
        assertEquals(7, dex.selected)
        dex.select(99)
        assertEquals(10, dex.selected)
    }
}
