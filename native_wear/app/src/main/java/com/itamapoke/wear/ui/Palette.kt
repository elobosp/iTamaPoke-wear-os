// Every colour that carries text lives here, and PaletteTest holds each pair
// to a readable contrast. Non-text colours keep the original RGB565 values
// (web/main.js's UI object).
package com.itamapoke.wear.ui

enum class TextRole { Title, Label, Value, Hint, Status, ButtonLabel, TypeChip }

/** A coloured button and the text on it. */
enum class Tone(val fill: Int, val text: Int) {
    Danger(0xFFB3261E.toInt(), 0xFFFFFFFF.toInt()),
    Warn(rgb565ToArgb(0xED07), rgb565ToArgb(0x2946)),
    Ok(rgb565ToArgb(0x5DCD), rgb565ToArgb(0x2946)),
    Neutral(rgb565ToArgb(0xDE97), rgb565ToArgb(0x2946)),
    Gloom(0xFF3A445A.toInt(), 0xFFC8D2E0.toInt()),
    Blue(0xFF2B6395.toInt(), 0xFFFFFFFF.toInt()),
    Pink(0xFFF3B7D9.toInt(), rgb565ToArgb(0x2946)),
}

object Palette {
    val bgDay = rgb565ToArgb(0xF77C)
    val bgNight = rgb565ToArgb(0x10C5)
    val ink = rgb565ToArgb(0x2946)
    val inkNight = rgb565ToArgb(0xDEFE)
    val track = rgb565ToArgb(0xDE97)
    val barOk = rgb565ToArgb(0x5DCD)
    val barWarn = rgb565ToArgb(0xED07)
    val barBad = rgb565ToArgb(0xEA87)
    val white = rgb565ToArgb(0xFFFF)

    /** The original hint colour (track) reads at 1.31:1 on the day background;
     *  this is the same tan, darkened. At night the original already passes. */
    private val hintDay = 0xFF6E5F46.toInt()

    fun text(role: TextRole, night: Boolean): Int = when (role) {
        TextRole.Hint -> if (night) track else hintDay
        TextRole.ButtonLabel -> ink
        TextRole.TypeChip -> white
        else -> if (night) inkNight else ink
    }

    /** What the text of [role] is drawn on. */
    fun background(role: TextRole, night: Boolean): Int = when (role) {
        TextRole.ButtonLabel -> white
        TextRole.TypeChip -> ink
        else -> if (night) bgNight else bgDay
    }
}
