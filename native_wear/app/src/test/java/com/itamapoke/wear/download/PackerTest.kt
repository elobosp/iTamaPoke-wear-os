package com.itamapoke.wear.download

import com.itamapoke.wear.assets.Tpk2
import com.itamapoke.wear.dex.Thumbs
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

private const val RED = 0xFFFF0000.toInt()
private const val CLEAR = 0

private val XML = """<?xml version="1.0"?>
<AnimData><Anims>
 <Anim><Name>Walk</Name><FrameWidth>2</FrameWidth><FrameHeight>1</FrameHeight>
  <Durations><Duration>3</Duration><Duration>10</Duration></Durations></Anim>
 <Anim><Name>Idle</Name><CopyOf>Walk</CopyOf></Anim>
</Anims></AnimData>""".toByteArray()

/** Two frames of 2x1 per row; every row is the same. */
private fun sheet(rows: Int) = Pixels(4, rows, IntArray(4 * rows) { if (it % 2 == 0) RED else CLEAR })

class PackerTest {
    private val anims = parseAnims(XML)

    @Test fun an_alias_uses_the_original_sheet_and_frames() {
        assertEquals("Walk", anims.getValue("Idle").sheet)
        assertEquals(listOf(3, 10), anims.getValue("Idle").durations)
    }

    @Test fun it_packs_what_the_watch_reads() {
        val sprite = Tpk2.parse(packSprite(anims) { sheet(8) }!!)!!
        val idle = sprite.actions[0]!!
        assertEquals(2, idle.frames)
        assertArrayEquals(intArrayOf(70, 233), idle.ms)  // never faster than 70 ms
        assertArrayEquals(byteArrayOf(0, -1, 0, -1), idle.pixels)
        assertEquals(1, sprite.palette.size)
    }

    @Test fun a_sheet_that_never_arrived_leaves_no_sprite() {
        assertNull(packSprite(anims) { null })
    }

    @Test fun the_thumbnails_skip_species_without_a_sprite() {
        val bytes = packSprite(anims) { sheet(1) }!!
        val atlas = Thumbs.parse(buildThumbs(3) { if (it == 2) bytes else null })!!
        assertNull(atlas.thumb(1, false))
        assertNotNull(atlas.thumb(2, false))
        assertEquals(2, atlas.thumb(2, false)!!.width)
    }

    // The player's own files, when this checkout has them: never committed.
    private val cache = File("../../build_spritecache")
    private val mons = File("../../Resources/mons")

    private fun png(file: File): Pixels? =
        file.takeIf(File::isFile)?.let { decodePng(it.readBytes()) }

    @Test fun it_matches_the_python_packer_byte_for_byte() {
        assumeTrue(cache.isDirectory && mons.isDirectory)
        var compared = 0
        for (dex in 152..386 step 9) {
            for (shiny in listOf(false, true)) {
                val number = "%04d".format(dex) + if (shiny) "s" else ""
                val xml = File(cache, "$number/AnimData.xml")
                val made = File(mons, "p%s%03d.bin".format(if (shiny) "s" else "", dex))
                if (!xml.isFile || !made.isFile) continue
                val bytes = packSprite(parseAnims(xml.readBytes())) {
                    png(File(cache, "$number/$it-Anim.png"))
                }
                assertArrayEquals("$number", made.readBytes(), bytes)
                compared++
            }
        }
        assertTrue("nothing to compare", compared > 20)
    }

    @Test fun the_thumbnails_match_the_ones_in_use() {
        assumeTrue(File(mons, "thumbs.bin").isFile)
        val theirs = Thumbs.parse(File(mons, "thumbs.bin").readBytes())!!
        val ours = Thumbs.parse(
            buildThumbs(386) { File(mons, "p%03d.bin".format(it)).takeIf(File::isFile)?.readBytes() },
        )!!
        for (dex in 1..386) {
            val a = theirs.thumb(dex, false) ?: continue
            assertArrayEquals("$dex", a.argb, ours.thumb(dex, false)?.argb)
        }
    }
}
