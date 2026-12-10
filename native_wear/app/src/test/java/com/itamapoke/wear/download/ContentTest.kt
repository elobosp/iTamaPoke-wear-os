package com.itamapoke.wear.download

import com.itamapoke.wear.assets.monsWriteDir
import com.itamapoke.wear.dex.Thumbs
import com.itamapoke.wear.dex.parseEntries
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private val ANIMS = """<AnimData><Anims><Anim><Name>Idle</Name>
<FrameWidth>2</FrameWidth><FrameHeight>1</FrameHeight>
<Durations><Duration>10</Duration></Durations></Anim></Anims></AnimData>""".toByteArray()

private fun species(text: String) = """{"flavor_text_entries":[
 {"flavor_text":"old","language":{"name":"es"}},
 ${listOf("es", "en", "fr", "de", "it", "ko").joinToString(",") {
    """{"flavor_text":"$text","language":{"name":"$it"}}"""
}}]}""".toByteArray()

class ContentTest {
    @get:Rule val tmp = TemporaryFolder()
    private val asked = java.util.Collections.synchronizedList(mutableListOf<String>())
    private var broken: (String) -> Boolean = { false }
    private var absent: (String) -> Boolean = { false }

    private fun content() = Content(
        dir = tmp.root,
        count = 2,
        fetch = { url ->
            asked += url
            when {
                broken(url) -> throw IOException("no network")
                absent(url) -> null
                url.endsWith("AnimData.xml") -> ANIMS
                url.endsWith(".png") -> byteArrayOf(1)
                url.endsWith(".ogg") -> byteArrayOf(7)
                else -> species("Una\\nsemilla\\fmuy “rara” — sí")
            }
        },
        decode = { Pixels(2, 1, intArrayOf(0xFFFF0000.toInt(), 0)) },
    )

    private fun run(): Boolean = content().run { _, _ -> }

    private fun names() = tmp.root.list()!!.sorted()

    @Test fun it_fetches_everything_the_watch_reads() {
        var last = 0 to 0
        assertTrue(content().run { done, total -> last = done to total })
        assertEquals(last.second, last.first)
        for (name in listOf("p001.bin", "ps002.bin", "psnd001.ogg", "thumbs.bin", "dex_entries_es.txt")) {
            assertTrue(name, name in names())
        }
        assertNotNull(Thumbs.parse(File(tmp.root, "thumbs.bin").readBytes())!!.thumb(2, false))
    }

    @Test fun the_newest_text_is_kept_on_one_plain_line() {
        run()
        val es = parseEntries(File(tmp.root, "dex_entries_es.txt").readText())
        assertEquals("Una semilla muy \"rara\" - sí", es[1])
        assertEquals(setOf(1, 2), es.keys)
    }

    @Test fun a_second_run_asks_for_nothing() {
        run()
        asked.clear()
        assertTrue(run())
        assertEquals(emptyList<String>(), asked.toList())
    }

    @Test fun files_already_there_are_left_alone() {
        File(tmp.root, "p001.bin").writeText("mine")
        File(tmp.root, "psnd001.m4a").writeText("mine")
        run()
        assertEquals("mine", File(tmp.root, "p001.bin").readText())
        assertFalse("psnd001.ogg" in names())
    }

    @Test fun texts_already_there_are_not_replaced() {
        File(tmp.root, "dex_entries_es.txt").writeText("1|mine\n")
        run()
        assertEquals("mine", parseEntries(File(tmp.root, "dex_entries_es.txt").readText())[1])
        assertNotNull(parseEntries(File(tmp.root, "dex_entries_en.txt").readText())[1])
    }

    @Test fun a_sheet_that_cannot_be_read_leaves_no_half_sprite() {
        val unreadable = Content(tmp.root, 1, { if (it.endsWith(".xml")) ANIMS else null }, { null })
        val sheet = Content(
            tmp.root, 1,
            { if (it.endsWith(".xml")) ANIMS else if (it.endsWith(".png")) byteArrayOf(1) else null },
            { null },
        )
        assertTrue(unreadable.run { _, _ -> })  // no such sheet: nothing to do
        assertFalse(sheet.run { _, _ -> })
        assertFalse("p001.bin" in names())
    }

    @Test fun half_a_battery_is_enough_without_the_charger() {
        assertTrue(powered(charging = false, level = 50))
        assertFalse(powered(charging = false, level = 49))
        assertTrue(powered(charging = true, level = 5))
    }

    @Test fun losing_the_charger_or_the_network_is_not_a_failure() {
        assertEquals(Verdict.Done, verdict(complete = true, blocked = false, failures = 0))
        assertEquals(Verdict.Wait, verdict(complete = false, blocked = true, failures = 99))
        assertEquals(Verdict.Again, verdict(complete = false, blocked = false, failures = 4))
        assertEquals(Verdict.GiveUp, verdict(complete = false, blocked = false, failures = 5))
    }

    @Test fun a_failed_download_leaves_no_file_and_the_next_run_finishes() {
        broken = { it.contains("/0001/") }
        assertFalse(run())
        assertFalse("p001.bin" in names())
        assertTrue("p002.bin" in names())
        assertTrue(names().none { it.endsWith(".part") })
        broken = { false }
        assertTrue(run())
        assertTrue("p001.bin" in names())
    }

    @Test fun a_species_without_a_shiny_sheet_is_not_a_failure() {
        absent = { it.contains("/0000/0001/") }
        assertTrue(run())
        assertFalse("ps001.bin" in names())
    }

    @Test fun it_gives_up_soon_when_the_network_is_gone() {
        broken = { true }
        val big = Content(tmp.root, 386, { asked += it; throw IOException() }, { null })
        assertFalse(big.run { _, _ -> })
        assertTrue(asked.size < 40)
    }

    @Test fun it_stops_when_told() {
        assertFalse(content().run(cancelled = { true }) { _, _ -> })
        assertEquals(emptyList<String>(), asked.toList())
    }

    @Test fun new_files_go_where_the_old_ones_are() {
        val root = tmp.root
        assertEquals(File(root, "mons"), monsWriteDir(root))
        File(root, "mons").deleteRecursively()
        File(root, "p001.bin").writeText("pushed straight in")
        assertEquals(root, monsWriteDir(root))
    }
}
