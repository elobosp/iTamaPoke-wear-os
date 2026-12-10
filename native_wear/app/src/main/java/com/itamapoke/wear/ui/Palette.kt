// Every colour that carries text lives here, and PaletteTest holds each pair
// to a readable contrast. Non-text colours keep the original RGB565 values
// (web/main.js's UI object).
package com.itamapoke.wear.ui

enum class TextRole { Title, Label, Value, Hint, Status, ButtonLabel, TypeChip }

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
