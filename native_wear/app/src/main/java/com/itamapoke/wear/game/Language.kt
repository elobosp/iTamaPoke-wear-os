package com.itamapoke.wear.game

/** The core's language number (Lang in i18n.h) for a Locale language code.
 *  The core itself defaults to English. */
fun coreLanguageFor(code: String): Int =
    listOf("es", "en", "fr", "de", "it", "pt", "ko").indexOf(code).let { if (it < 0) 1 else it }
