package com.itamapoke.wear.ui

import com.itamapoke.wear.battle.BattleButton
import com.itamapoke.wear.panel.shortBattleLabel
import com.itamapoke.wear.panel.shortHint
import com.itamapoke.wear.panel.shortLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class LayoutTest {
    @Test fun every_text_role_is_at_least_22_units() {
        for (role in TextRole.values()) assertTrue("$role", Layout.textSize(role) >= 22f)
    }

    @Test fun titles_and_primary_labels_are_28_to_36() {
        assertTrue(Layout.textSize(TextRole.Title) in 28f..36f)
        assertTrue(Layout.textSize(TextRole.Status) in 28f..36f)
    }

    @Test fun hit_test_hits_each_button_center() {
        assertEquals(Action.Feed, Layout.hitTest(140f, 390f))
        assertEquals(Action.Play, Layout.hitTest(202f, 404f))
        assertEquals(Action.Light, Layout.hitTest(264f, 404f))
        assertEquals(Action.Clean, Layout.hitTest(326f, 390f))
    }

    @Test fun overlapping_hit_areas_go_to_the_nearest_button() {
        assertEquals(Action.Play, Layout.hitTest(232f, 404f))
        assertEquals(Action.Light, Layout.hitTest(234f, 404f))
    }

    @Test fun hit_test_misses_away_from_the_buttons() {
        assertNull(Layout.hitTest(233f, 340f))
        assertNull(Layout.hitTest(80f, 390f))
        assertNull(Layout.hitTest(233f, 233f))
    }

    @Test fun hit_test_outside_screen_is_null() {
        assertNull(Layout.hitTest(-10f, -10f))
        assertNull(Layout.hitTest(500f, 390f))
    }

    @Test fun labels_stay_inside_the_round_safe_area() {
        for (slot in TextSlot.values()) {
            val half = Layout.textSize(slot.role) / 2
            for (x in listOf(slot.left, slot.left + slot.maxWidth)) {
                for (y in listOf(slot.cy - half, slot.cy + half)) {
                    val d = hypot(x - 233f, y - 233f)
                    assertTrue("$slot corner ($x,$y) is $d from the centre", d <= 233f)
                }
            }
        }
    }

    @Test fun every_slot_holds_its_worst_case_at_the_minimum_size() {
        // Monospace advance is 0.6 em; text shrinks down to 22 units to fit.
        for (slot in TextSlot.values()) {
            assertTrue("$slot", slot.maxWidth >= slot.minChars * 0.6f * Layout.minTextUnits)
        }
    }

    @Test fun the_battle_result_does_not_run_into_its_buttons() {
        val slot = TextSlot.BattleExtra
        val plateBottom = slot.cy + Layout.textSize(slot.role) / 2 + 4
        assertTrue("$plateBottom", plateBottom <= BattleButton.Ok.top)
        assertTrue("$plateBottom", plateBottom <= BattleButton.Catch.top)
    }

    @Test fun the_pokedex_back_hint_holds_its_longest_translation() {
        assertTrue(TextSlot.DexBack.minChars >= "toque para voltar".length)
    }

    @Test fun food_menu_columns() {
        assertEquals(0, Layout.foodAt(110f, 300f))
        assertEquals(1, Layout.foodAt(170f, 300f))
        assertEquals(3, Layout.foodAt(365f, 352f))
        assertNull(Layout.foodAt(100f, 300f))
        assertNull(Layout.foodAt(200f, 360f))
    }

    @Test fun starter_rows() {
        assertEquals(0, Layout.starterRowAt(233f, 150f))
        assertEquals(1, Layout.starterRowAt(233f, 240f))
        assertEquals(2, Layout.starterRowAt(233f, 364f))
        assertNull(Layout.starterRowAt(233f, 200f))
        assertNull(Layout.starterRowAt(40f, 150f))
    }

    @Test fun text_that_fits_is_left_alone_then_shrunk_then_cut() {
        val measure = { s: String, size: Float -> s.length * 0.6f * size }
        assertEquals("abc" to 34f, Layout.fitText("abc", 34f, 100f, measure))
        val (text, size) = Layout.fitText("abcdefg", 34f, 120f, measure)
        assertEquals("abcdefg", text)
        assertTrue(size < 34f && size >= 22f && measure(text, size) <= 120f)
        val (cut, min) = Layout.fitText("abcdefghijklmnop", 34f, 120f, measure)
        assertEquals(22f, min, 0f)
        assertTrue(cut.endsWith("…") && measure(cut, min) <= 120f)
    }

    private fun assertFits(slot: TextSlot, shown: String) = assertTrue(
        "$slot: $shown",
        shown.length * 0.6f * Layout.minTextUnits <= slot.maxWidth,
    )

    // The core's own words in es, en, fr, de, it and pt (upstream-expanded/i18n.cpp).
    @Test fun the_battle_words_fit_in_every_language() {
        val words = mapOf(
            TextSlot.Attack to "ATACAR ATTACK ATTAQUE ANGRIFF ATTACCA",
            TextSlot.Dodge to "ESQUIVAR DODGE ESQUIVE AUSWEICHEN SCHIVA DESVIAR",
            TextSlot.RunButton to "HUIR RUN FUIR FLIEHEN FUGGI FUGIR",
        ).mapValues { it.value.split(" ") } + mapOf(
            TextSlot.Rest to listOf("DESCANSAR 2", "REST 2", "REPOS 2", "RUHEN 2", "RIPOSA 2"),
            TextSlot.BattleTitle to listOf(
                "COMBATE SALVAJE", "WILD BATTLE", "COMBAT SAUVAGE", "WILDER KAMPF",
                "LOTTA SELVATICA", "BATALHA SELVAGEM",
            ),
        )
        for ((slot, list) in words) for (word in list) assertFits(slot, shortBattleLabel(word))
    }

    @Test fun a_shortened_rest_keeps_the_rests_left() {
        assertEquals("CURA 2", shortBattleLabel("DESCANSAR 2"))
    }

    @Test fun a_name_and_level_fit_beside_the_rival() {
        for (label in listOf("BULBASAUR Lv.12", "CHARMANDER Lv.100", "ABCDEFGHIJK Lv.100")) {
            assertFits(TextSlot.PlayerLabel, shortLevel(label))
            assertFits(TextSlot.EnemyLabel, shortLevel(label))
        }
        assertEquals("PIKACHU Lv.7", shortLevel("PIKACHU Lv.7"))
        assertEquals("CHARMANDER 12", shortLevel("CHARMANDER Lv.12"))
    }

    @Test fun the_pokedex_back_hint_fits_in_every_language() {
        val hints = listOf(
            "tap to go back", "toca para volver", "touche pour revenir",
            "tippen: zurueck", "tocca per tornare", "toque para voltar",
        )
        for (hint in hints) assertFits(TextSlot.DexBack, shortHint(hint))
    }
}
