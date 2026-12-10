package com.itamapoke.wear.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SynthTest {
    private val golden = javaClass.getResource("/sfx_golden.txt")!!.readText().trim().lines()

    private fun hash(samples: ShortArray): String {
        var hash = 0x811c9dc5.toInt()
        for (s in samples) {
            val v = s.toInt() and 0xFFFF
            hash = (hash xor (v and 0xFF)) * 0x01000193
            hash = (hash xor (v ushr 8)) * 0x01000193
        }
        return Integer.toHexString(hash)
    }

    @Test fun every_effect_sounds_like_the_web_build() {
        assertEquals(golden.size, Synth.count)
        for (line in golden) {
            val (id, length, expected) = line.split(" ")
            val samples = Synth.render(id.toInt())!!
            assertEquals("length of effect $id", length.toInt(), samples.size)
            assertEquals("samples of effect $id", expected, hash(samples))
        }
    }

    @Test fun an_unknown_effect_is_silence() {
        assertNull(Synth.render(-1))
        assertNull(Synth.render(Synth.count))
    }
}
