// The player's own Pokedex files from mons/: entry texts and the thumbnail
// atlas (a port of web/dexentry.js and web/thumbs.js).
package com.itamapoke.wear.dex

import com.itamapoke.wear.ui.rgb565ToArgb

/** `<dex>|<text>` per line; blank lines, comments and junk are skipped. */
fun parseEntries(raw: String): Map<Int, String> = buildMap {
    for (line in raw.lineSequence()) {
        val trimmed = line.trim()
        val bar = trimmed.indexOf('|')
        if (trimmed.startsWith("#") || bar < 0) continue
        val dex = trimmed.substring(0, bar).trim().toIntOrNull() ?: continue
        val text = trimmed.substring(bar + 1).trim()
        if (text.isNotEmpty()) put(dex, text)
    }
}

class Thumb(val width: Int, val height: Int, val argb: IntArray)

private const val SILHOUETTE = 0x18C4
private const val TRANSPARENT = 0xFF

/** "TPTH", u16 count, u32 offset per species; at each offset w, h, palette
 *  size, RGB565 palette, w*h indices. */
class Thumbs private constructor(private val bytes: ByteArray, private val count: Int) {
    fun thumb(dex: Int, silhouette: Boolean): Thumb? {
        if (dex !in 1..count) return null
        val entry = 6 + 4 * (dex - 1)
        val offset = u16(entry) or (u16(entry + 2) shl 16)
        if (offset <= 0 || offset + 3 > bytes.size) return null
        val width = u8(offset)
        val height = u8(offset + 1)
        val colors = u8(offset + 2)
        val palette = offset + 3
        val data = palette + colors * 2
        if (width == 0 || height == 0 || data + width * height > bytes.size) return null
        val argb = IntArray(width * height) { i ->
            val index = u8(data + i)
            if (index == TRANSPARENT || index >= colors) {
                0
            } else {
                rgb565ToArgb(if (silhouette) SILHOUETTE else u16(palette + index * 2))
            }
        }
        return Thumb(width, height, argb)
    }

    private fun u8(at: Int) = bytes[at].toInt() and 0xFF
    private fun u16(at: Int) = u8(at) or (u8(at + 1) shl 8)

    companion object {
        fun parse(bytes: ByteArray): Thumbs? {
            if (bytes.size <= 6 || String(bytes, 0, 4, Charsets.US_ASCII) != "TPTH") return null
            val count = (bytes[4].toInt() and 0xFF) or ((bytes[5].toInt() and 0xFF) shl 8)
            if (6 + count * 4 > bytes.size) return null
            return Thumbs(bytes, count)
        }
    }
}
