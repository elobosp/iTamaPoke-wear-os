package com.itamapoke.wear.panel

import org.junit.Assert.assertEquals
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
}
