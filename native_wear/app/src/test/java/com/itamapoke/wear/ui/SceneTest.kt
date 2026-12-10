package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The golden file is what web/scene.js draws; see tools/golden_scene.js. */
class SceneTest {
    private val golden: List<Pair<String, List<String>>> by lazy {
        val text = javaClass.getResource("/scene_golden.txt")!!.readText()
        text.trim().split("case ").filter { it.isNotBlank() }.map { block ->
            val lines = block.trim().lines()
            lines.first() to lines.drop(1)
        }
    }

    @Test fun draws_exactly_what_the_web_scene_draws() {
        assertTrue(golden.size > 30)
        for ((head, expected) in golden) {
            val (biome, now, hour, sleeping, night) = head.split(" ").map { it.toLong() }
            assertEquals(
                "night for $head",
                night == 1L,
                Scene.isNight(hour.toInt(), sleeping == 1L),
            )
            val got = Scene.ops(biome.toInt(), now, hour.toInt(), night == 1L).map { it.toString() }
            assertEquals(head, expected, got)
        }
    }

    @Test fun night_starts_at_20_and_ends_at_6() {
        assertTrue(Scene.isNight(5, false))
        assertTrue(!Scene.isNight(6, false))
        assertTrue(!Scene.isNight(19, false))
        assertTrue(Scene.isNight(20, false))
        assertTrue(Scene.isNight(12, true))
    }
}
