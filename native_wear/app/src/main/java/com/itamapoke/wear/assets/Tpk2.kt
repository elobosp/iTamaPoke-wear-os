// TPK2 sprite reader, a port of web/sprites.js (itself of upstream's sdmon):
// "TPK2" | nActs:u8 | palCount:u16 | pal[palCount]:u16 RGB565
// per action: id:u8 w:u8 h:u8 frames:u8 | ms[frames]:u16 | w*h*frames bytes
// Pixels are palette indices; 0xFF is transparent. Numbers are little-endian.
package com.itamapoke.wear.assets

import com.itamapoke.wear.ui.rgb565ToArgb

private const val ACTION_COUNT = 12
private const val ACTION_IDLE = 0
private const val MAX_FRAMES = 24
private const val TRANSPARENT = 0xFF

class Tpk2Action(
    val w: Int,
    val h: Int,
    val frames: Int,
    /** Rows down to the lowest one carrying a pixel in any frame (the feet). */
    val base: Int,
    val ms: IntArray,
    val pixels: ByteArray,
)

class Tpk2Sprite(val palette: IntArray, val actions: Array<Tpk2Action?>)

object Tpk2 {
    /** Null for anything truncated or foreign: there is no partial sprite. */
    fun parse(b: ByteArray): Tpk2Sprite? {
        if (b.size < 7 || String(b, 0, 4, Charsets.US_ASCII) != "TPK2") return null
        fun u8(i: Int) = b[i].toInt() and 0xFF
        fun u16(i: Int) = u8(i) or (u8(i + 1) shl 8)

        val actionsDeclared = u8(4)
        val colours = u16(5)
        if (colours !in 1..256 || 7 + colours * 2 > b.size) return null
        val palette = IntArray(colours) { rgb565ToArgb(u16(7 + it * 2)) }

        val actions = arrayOfNulls<Tpk2Action>(ACTION_COUNT)
        var p = 7 + colours * 2
        for (n in 0 until actionsDeclared) {
            if (p + 4 > b.size) break
            val id = u8(p)
            val w = u8(p + 1)
            val h = u8(p + 2)
            val frames = u8(p + 3)
            p += 4
            if (id >= ACTION_COUNT || w == 0 || h == 0 || frames !in 1..MAX_FRAMES ||
                p + frames * 2 + w * h * frames > b.size
            ) {
                return null
            }
            val start = p
            val ms = IntArray(frames) { u16(start + it * 2) }
            p += frames * 2
            val pixels = b.copyOfRange(p, p + w * h * frames)
            p += pixels.size
            actions[id] = Tpk2Action(w, h, frames, baseRow(pixels, w, h), ms, pixels)
        }
        return if (actions.all { it == null }) null else Tpk2Sprite(palette, actions)
    }

    private fun baseRow(pixels: ByteArray, w: Int, h: Int): Int {
        for (row in h - 1 downTo 0) {
            for (start in row * w until pixels.size step w * h) {
                for (x in 0 until w) {
                    if (pixels[start + x].toInt() and 0xFF != TRANSPARENT) return row + 1
                }
            }
        }
        return 1
    }

    fun frameIndexAt(a: Tpk2Action, elapsedMs: Long, loop: Boolean): Int {
        val total = a.ms.sum().let { if (it == 0) 100 else it }
        if (!loop && elapsedMs >= total) return a.frames - 1
        var t = elapsedMs.coerceAtLeast(0) % total
        var i = 0
        var steps = 0
        while (t >= a.ms[i]) {
            t -= a.ms[i]
            i = (i + 1) % a.frames
            // An all-zero ms[] would otherwise spin forever.
            if (++steps > a.frames) return 0
        }
        return i
    }

    /** One frame as ARGB pixels, row by row; transparent pixels are 0. */
    fun frameArgb(s: Tpk2Sprite, act: Int, frame: Int): IntArray? {
        val a = s.actions.getOrNull(act) ?: return null
        if (frame !in 0 until a.frames) return null
        val start = frame * a.w * a.h
        return IntArray(a.w * a.h) {
            val index = a.pixels[start + it].toInt() and 0xFF
            if (index == TRANSPARENT || index >= s.palette.size) 0 else s.palette[index]
        }
    }

    /** Whole-pixel zoom, as TPSprite.scale(for:max:). */
    fun scaleFor(s: Tpk2Sprite, a: Tpk2Action, maxS: Int = 5): Int {
        val idleH = s.actions[ACTION_IDLE]?.h ?: 0
        var scale = (if (idleH > 0) 170 / idleH else maxS).coerceIn(2, maxS)
        while (scale > 2 && a.h * scale > 250) scale--
        return scale
    }
}
