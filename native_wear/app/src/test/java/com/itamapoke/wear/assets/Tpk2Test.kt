package com.itamapoke.wear.assets

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream

private class Act(
    val id: Int, val w: Int, val h: Int, val frames: Int,
    val ms: IntArray = IntArray(frames) { 100 },
    val pixels: ByteArray = ByteArray(w * h * frames),
)

private fun ByteArrayOutputStream.u16(v: Int) {
    write(v and 0xFF)
    write((v shr 8) and 0xFF)
}

private fun buildTpk2(vararg acts: Act, palette: IntArray = intArrayOf(0x2946, 0xF77C)): ByteArray {
    val out = ByteArrayOutputStream()
    out.write("TPK2".toByteArray())
    out.write(acts.size)
    out.u16(palette.size)
    palette.forEach { out.u16(it) }
    for (a in acts) {
        out.write(a.id); out.write(a.w); out.write(a.h); out.write(a.frames)
        a.ms.forEach { out.u16(it) }
        out.write(a.pixels)
    }
    return out.toByteArray()
}

private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

private fun action(h: Int, ms: IntArray = intArrayOf(100)) =
    Tpk2Action(1, h, ms.size, h, ms, ByteArray(h * ms.size))

class Tpk2Test {
    @Test fun parses_single_action() {
        val s = Tpk2.parse(buildTpk2(Act(0, 2, 2, 2, intArrayOf(50, 70), bytes(0, 1, 1, 0, 1, 1, 1, 1))))!!
        assertArrayEquals(intArrayOf(0xFF292831.toInt(), 0xFFF7EFE6.toInt()), s.palette)
        assertEquals(12, s.actions.size)
        val a = s.actions[0]!!
        assertEquals(listOf(2, 2, 2), listOf(a.w, a.h, a.frames))
        assertArrayEquals(intArrayOf(50, 70), a.ms)
        assertArrayEquals(bytes(0, 1, 1, 0, 1, 1, 1, 1), a.pixels)
        assertNull(s.actions[1])
    }

    @Test fun rejects_bad_magic() {
        val b = buildTpk2(Act(0, 1, 1, 1))
        b[3] = '1'.code.toByte()
        assertNull(Tpk2.parse(b))
        assertNull(Tpk2.parse(ByteArray(0)))
        assertNull(Tpk2.parse(ByteArray(6)))
    }

    @Test fun rejects_truncated_pixels() {
        val b = buildTpk2(Act(0, 4, 4, 2))
        assertNull(Tpk2.parse(b.copyOf(b.size - 1)))
    }

    @Test fun rejects_zero_frames_and_oversized_palette() {
        assertNull(Tpk2.parse(buildTpk2(Act(0, 1, 1, 0))))
        assertNull(Tpk2.parse(buildTpk2(Act(0, 1, 1, 25))))
        assertNull(Tpk2.parse(buildTpk2(Act(0, 1, 1, 1), palette = IntArray(257))))
        assertNull(Tpk2.parse(buildTpk2(Act(0, 1, 1, 1), palette = IntArray(0))))
        assertNull(Tpk2.parse(buildTpk2(Act(12, 1, 1, 1))))
        assertNull(Tpk2.parse(buildTpk2(Act(0, 0, 1, 1))))
    }

    @Test fun rejects_a_file_with_no_actions() = assertNull(Tpk2.parse(buildTpk2()))

    @Test fun transparent_index_ff_is_alpha_zero() {
        val s = Tpk2.parse(buildTpk2(Act(0, 3, 1, 1, pixels = bytes(0xFF, 0, 9))))!!
        // 9 is past the two-colour palette: transparent too, not a crash.
        assertArrayEquals(intArrayOf(0, 0xFF292831.toInt(), 0), Tpk2.frameArgb(s, 0, 0))
        assertNull(Tpk2.frameArgb(s, 0, 1))
        assertNull(Tpk2.frameArgb(s, 0, -1))
        assertNull(Tpk2.frameArgb(s, 3, 0))
        assertNull(Tpk2.frameArgb(s, 99, 0))
    }

    @Test fun base_is_lowest_row_with_a_pixel() {
        // Frame 0 reaches row 1, frame 1 reaches row 2, row 3 stays empty.
        val px = bytes(
            0xFF, 0, 0xFF, 0xFF,
            0xFF, 0xFF, 0, 0xFF,
        )
        val s = Tpk2.parse(buildTpk2(Act(0, 1, 4, 2, pixels = px)))!!
        assertEquals(3, s.actions[0]!!.base)
    }

    @Test fun frame_index_loops_and_clamps() {
        val a = action(1, intArrayOf(100, 200, 300))
        assertEquals(0, Tpk2.frameIndexAt(a, 0, true))
        assertEquals(1, Tpk2.frameIndexAt(a, 100, true))
        assertEquals(2, Tpk2.frameIndexAt(a, 599, true))
        assertEquals(0, Tpk2.frameIndexAt(a, 600, true))
        assertEquals(2, Tpk2.frameIndexAt(a, 600, false))
        assertEquals(2, Tpk2.frameIndexAt(a, 9_000_000_000L, false))
    }

    @Test fun zero_ms_does_not_spin_forever() {
        assertEquals(0, Tpk2.frameIndexAt(action(1, intArrayOf(0, 0)), 50, true))
    }

    @Test fun scale_matches_js_rule() {
        fun sprite(idleH: Int) =
            Tpk2Sprite(IntArray(1), arrayOfNulls<Tpk2Action>(12).also { it[0] = action(idleH) })
        assertEquals(5, Tpk2.scaleFor(sprite(34), action(34)))
        assertEquals(4, Tpk2.scaleFor(sprite(34), action(60)))   // 60*5 > 250
        assertEquals(2, Tpk2.scaleFor(sprite(100), action(100)))
        assertEquals(2, Tpk2.scaleFor(sprite(100), action(200))) // never below 2
        val noIdle = Tpk2Sprite(IntArray(1), arrayOfNulls(12))
        assertEquals(5, Tpk2.scaleFor(noIdle, action(10)))
    }

    @Test fun survives_a_cut_between_actions() {
        // Declares two actions but holds one: keep what is whole, like the JS.
        val b = buildTpk2(Act(0, 1, 1, 1))
        b[4] = 2
        assertNotNull(Tpk2.parse(b))
    }
}
