package com.itamapoke.wear.ui

import kotlin.math.pow
import kotlin.math.roundToInt

/** RGB565 to opaque ARGB, rounding like web/main.js's rgb565(). */
fun rgb565ToArgb(v: Int): Int {
    val r = (((v shr 11) and 0x1f) * 255f / 31f).roundToInt()
    val g = (((v shr 5) and 0x3f) * 255f / 63f).roundToInt()
    val b = ((v and 0x1f) * 255f / 31f).roundToInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private fun luminance(argb: Int): Double {
    fun channel(shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

/** WCAG contrast ratio, 1.0 to 21.0. */
fun contrastRatio(fg: Int, bg: Int): Double {
    val a = luminance(fg)
    val b = luminance(bg)
    return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
}
