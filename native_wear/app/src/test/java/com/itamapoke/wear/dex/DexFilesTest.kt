package com.itamapoke.wear.dex

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DexFilesTest {
    @Test fun entry_lines_are_number_bar_text() {
        val entries = parseEntries("# comment\r\n1|A seed.\r\n\r\n 25 | Sparks. \nbad line\nx|y\n")
        assertEquals(mapOf(1 to "A seed.", 25 to "Sparks."), entries)
    }

    // "TPTH", two species, offsets; species 1 is 2x2 with one red entry,
    // species 2 has no picture.
    private val atlas = byteArrayOf(
        'T'.code.toByte(), 'P'.code.toByte(), 'T'.code.toByte(), 'H'.code.toByte(),
        2, 0,
        14, 0, 0, 0,
        0, 0, 0, 0,
        2, 2, 1,
        0x00, 0xF8.toByte(),
        0, 0xFF.toByte(), 0xFF.toByte(), 0,
    )

    @Test fun a_thumbnail_keeps_its_holes() {
        val thumb = Thumbs.parse(atlas)!!.thumb(1, silhouette = false)!!
        assertEquals(2, thumb.width)
        val red = 0xFFFF0000.toInt()
        assertArrayEquals(intArrayOf(red, 0, 0, red), thumb.argb)
    }

    @Test fun an_unknown_species_is_a_dark_shape() {
        val thumb = Thumbs.parse(atlas)!!.thumb(1, silhouette = true)!!
        assertEquals(thumb.argb[0], thumb.argb[3])
        assertEquals(0, thumb.argb[1])
        assert(thumb.argb[0] != 0xFFFF0000.toInt())
    }

    @Test fun missing_or_broken_pictures_are_null_not_a_crash() {
        val thumbs = Thumbs.parse(atlas)!!
        assertNull(thumbs.thumb(2, false))
        assertNull(thumbs.thumb(3, false))
        assertNull(thumbs.thumb(0, false))
        assertNull(Thumbs.parse(byteArrayOf(1, 2, 3)))
        assertNull(Thumbs.parse(atlas.copyOf(16))!!.thumb(1, false))
    }

    @Test fun an_offset_past_any_file_is_not_a_crash() {
        val broken = byteArrayOf(
            'T'.code.toByte(), 'P'.code.toByte(), 'T'.code.toByte(), 'H'.code.toByte(), 1, 0,
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x7F,
        )
        assertNull(Thumbs.parse(broken)!!.thumb(1, false))
    }
}
