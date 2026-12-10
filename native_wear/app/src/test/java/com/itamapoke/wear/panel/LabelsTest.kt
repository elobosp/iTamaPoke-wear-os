package com.itamapoke.wear.panel

import com.itamapoke.wear.audio.SoundMode
import com.itamapoke.wear.download.Download
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The core's strings for these are the web's: "SET TIME" for the settings
// screen and "tap name: rename" for what is a button here.
class LabelsTest {
    @Test fun settings_and_rename_say_what_they_are() {
        assertEquals("AJUSTES", settingsLabel(0))
        assertEquals("SETTINGS", settingsLabel(1))
        assertEquals("RENOMBRAR", renameLabel(0))
        assertEquals("RENAME", renameLabel(1))
    }

    @Test fun an_unknown_language_reads_english() {
        assertEquals("SETTINGS", settingsLabel(42))
        assertEquals("RENAME", renameLabel(-1))
    }

    @Test fun help_is_named_in_each_language() {
        assertEquals("AYUDA", helpLabel(0))
        assertEquals("HELP", helpLabel(1))
        assertEquals("HELP", helpLabel(99))
    }

    @Test fun the_sound_row_says_what_it_is_and_what_is_on() {
        assertEquals("SONIDO", soundTitle(0))
        assertEquals("ACTIVADO", soundValue(SoundMode.Full, 0))
        assertEquals("SOLO VIBRACIÓN", soundValue(SoundMode.Vibrate, 0))
        assertEquals("APAGADO", soundValue(SoundMode.Silent, 0))
    }

    @Test fun every_language_names_the_three_sound_settings_apart() {
        for (language in 0..7) {
            assertTrue(soundTitle(language).isNotEmpty())
            assertEquals(3, SoundMode.values().map { soundValue(it, language) }.toSet().size)
        }
        assertEquals("OFF", soundValue(SoundMode.Silent, 99))
    }

    @Test fun notices_read_yes_or_no() {
        assertEquals("AVISOS", noticesTitle(0))
        assertEquals("SÍ", yesNo(true, 0))
        assertEquals("NO", yesNo(false, 99))
    }

    @Test fun the_download_row_shows_how_far_it_is() {
        assertEquals("BAJANDO 45%", downloadValue(Download.Running, 45, 0))
        assertEquals("COMPLETO", downloadValue(Download.Done, 0, 0))
        assertEquals("ESPERA BATERÍA Y WI-FI", downloadValue(Download.Waiting, 0, 0))
        for (language in 0..7) {
            val shown = Download.values().map { downloadValue(it, 0, language) }
            assertEquals(shown.size, shown.toSet().size)
        }
    }
}
