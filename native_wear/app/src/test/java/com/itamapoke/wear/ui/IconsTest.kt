package com.itamapoke.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Literals come from tools/golden_icons.js, which runs web/icons.js. */
class IconsTest {
    private fun check(icon: PixelIcon, side: Int, checksum: Long) {
        assertEquals(side, icon.w)
        assertEquals(side, icon.h)
        assertEquals(side * side, icon.argb.size)
        var sum = 0L
        icon.argb.forEachIndexed { i, v ->
            sum = (sum + (v.toLong() and 0xFFFFFFFFL) * (i + 1)) and 0xFFFFFFFFL
        }
        assertEquals(checksum, sum)
    }

    @Test fun icon_food_matches_js() = check(Icons.food, 16, 1684112592L)
    @Test fun icon_play_matches_js() = check(Icons.play, 16, 2435041199L)
    @Test fun icon_light_matches_js() = check(Icons.light, 16, 349470811L)
    @Test fun icon_clean_matches_js() = check(Icons.clean, 16, 1106714845L)
    @Test fun icon_candy_matches_js() = check(Icons.candy, 16, 1475548206L)
    @Test fun icon_poop_matches_js() = check(Icons.poop, 32, 25233107L)
    @Test fun icon_heart_matches_js() = check(Icons.heart, 32, 4159880792L)

    @Test fun berries_are_red_blue_green_in_core_order() {
        assertEquals(3, Icons.berries.size)
        check(Icons.berries[0], 16, 1684112592L)
        check(Icons.berries[1], 16, 1263138227L)
        check(Icons.berries[2], 16, 1986812700L)
    }
}
