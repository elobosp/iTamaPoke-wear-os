package com.itamapoke.wear.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Smallest valid TPK2: one idle frame of one pixel, [w] pixels wide to tell files apart. */
private fun tiny(w: Int): ByteArray {
    val head = byteArrayOf(
        'T'.code.toByte(), 'P'.code.toByte(), 'K'.code.toByte(), '2'.code.toByte(),
        1, 1, 0, 0, 0, 0, w.toByte(), 1, 1, 100, 0,
    )
    return head + ByteArray(w)
}

class MonsDirTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun put(path: String, bytes: ByteArray) =
        File(tmp.root, path).apply { parentFile!!.mkdirs() }.writeBytes(bytes)

    private fun width(m: MonsDir, dex: Int, shiny: Boolean = false) =
        m.sprite(dex, shiny)?.actions?.get(0)?.w

    @Test fun finds_in_mons_subdir() {
        put("mons/p004.bin", tiny(2))
        put("p004.bin", tiny(9))
        assertEquals(2, width(MonsDir(tmp.root), 4))
        assertTrue(MonsDir(tmp.root).hasAny())
    }

    @Test fun finds_in_root_when_no_subdir() {
        put("p004.bin", tiny(3))
        assertEquals(3, width(MonsDir(tmp.root), 4))
        assertTrue(MonsDir(tmp.root).hasAny())
    }

    @Test fun shiny_falls_back_to_normal() {
        put("mons/p007.bin", tiny(2))
        put("mons/ps001.bin", tiny(5))
        put("mons/p001.bin", tiny(4))
        val m = MonsDir(tmp.root)
        assertEquals(2, width(m, 7, shiny = true))
        assertEquals(5, width(m, 1, shiny = true))
        assertEquals(4, width(m, 1))
    }

    @Test fun missing_dir_returns_null_and_hasAny_false() {
        val m = MonsDir(File(tmp.root, "nope"))
        assertNull(m.sprite(1, false))
        assertFalse(m.hasAny())
        put("mons/thumbs.bin", byteArrayOf(1))
        assertFalse(MonsDir(tmp.root).hasAny())
    }

    @Test fun garbage_file_returns_null() {
        put("mons/p002.bin", byteArrayOf(1, 2, 3))
        assertNull(MonsDir(tmp.root).sprite(2, false))
        assertNull(MonsDir(tmp.root).sprite(-1, false))
    }

    @Test fun cache_evicts_beyond_size() {
        for (i in 1..30) put("mons/p%03d.bin".format(i), tiny(i))
        val m = MonsDir(tmp.root, cacheSize = 24)
        val first = m.sprite(1, false)
        assertSame(first, m.sprite(1, false))
        for (i in 2..30) assertEquals(i, width(m, i))
        put("mons/p001.bin", tiny(40))
        assertEquals(40, width(m, 1))  // evicted, so read again
    }

    @Test fun clearCache_rereads_changed_file() {
        put("mons/p001.bin", tiny(2))
        val m = MonsDir(tmp.root)
        assertEquals(2, width(m, 1))
        put("mons/p001.bin", tiny(6))
        assertEquals(2, width(m, 1))
        m.clearCache()
        assertEquals(6, width(m, 1))
    }

    @Test fun a_miss_is_not_asked_of_the_disk_every_frame_but_clearCache_forgets_it() {
        val m = MonsDir(tmp.root)
        assertNull(m.sprite(1, false))
        put("mons/p001.bin", tiny(2))
        assertNull(m.sprite(1, false))
        m.clearCache()
        assertNotNull(m.sprite(1, false))
    }

    @Test fun entry_texts_follow_the_language_and_fall_back_to_english() {
        put("mons/p001.bin", tiny(1))
        put("mons/dex_entries_en.txt", "1|A seed.".toByteArray())
        put("mons/dex_entries_es.txt", "1|Una semilla.".toByteArray())
        val mons = MonsDir(tmp.root)
        assertEquals("Una semilla.", mons.entry(1, "es"))
        assertEquals("A seed.", mons.entry(1, "pt"))
        assertNull(mons.entry(2, "es"))
    }

    @Test fun a_cry_is_found_whatever_its_container() {
        put("mons/p001.bin", tiny(1))
        put("mons/psnd001.m4a", byteArrayOf(1))
        put("mons/psnd002.ogg", byteArrayOf(1))
        val mons = MonsDir(tmp.root)
        assertEquals("psnd001.m4a", mons.cry(1)?.name)
        assertEquals("psnd002.ogg", mons.cry(2)?.name)
        assertNull(mons.cry(3))
    }
}
