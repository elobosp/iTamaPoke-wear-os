package com.itamapoke.wear.download

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.util.zip.InflaterInputStream
import kotlin.math.abs

/** Enough PNG for SpriteCollab's sheets, since unit tests have no decoder:
 *  not interlaced, 8 bits per sample (palettes also 1, 2 or 4). */
internal fun decodePng(bytes: ByteArray): Pixels {
    val input = DataInputStream(bytes.inputStream())
    input.skipBytes(8)
    var width = 0
    var height = 0
    var depth = 0
    var type = 0
    var palette = IntArray(0)
    var alpha = ByteArray(0)
    val data = ByteArrayOutputStream()
    while (input.available() > 0) {
        val size = input.readInt()
        val name = String(ByteArray(4).also(input::readFully), Charsets.US_ASCII)
        val chunk = ByteArray(size).also(input::readFully)
        input.skipBytes(4)
        when (name) {
            "IHDR" -> DataInputStream(chunk.inputStream()).let {
                width = it.readInt()
                height = it.readInt()
                depth = it.read()
                type = it.read()
                it.skipBytes(2)
                require(it.read() == 0) { "interlaced" }
            }
            "PLTE" -> palette = IntArray(size / 3) {
                (chunk[it * 3].toInt() and 255 shl 16) or
                    (chunk[it * 3 + 1].toInt() and 255 shl 8) or (chunk[it * 3 + 2].toInt() and 255)
            }
            "tRNS" -> alpha = chunk
            "IDAT" -> data.write(chunk)
        }
    }
    require(depth == 8 || type == 3) { "depth $depth type $type" }
    val channels = when (type) { 2 -> 3; 4 -> 2; 6 -> 4; else -> 1 }
    val stride = (width * channels * depth + 7) / 8
    val step = maxOf(1, channels * depth / 8)
    val raw = DataInputStream(InflaterInputStream(data.toByteArray().inputStream()))
    var above = ByteArray(stride)
    val argb = IntArray(width * height)
    for (y in 0 until height) {
        val filter = raw.read()
        val line = ByteArray(stride).also(raw::readFully)
        for (i in 0 until stride) {
            val a = if (i >= step) line[i - step].toInt() and 255 else 0
            val b = above[i].toInt() and 255
            val c = if (i >= step) above[i - step].toInt() and 255 else 0
            val add = when (filter) {
                1 -> a
                2 -> b
                3 -> (a + b) / 2
                4 -> {
                    val p = a + b - c
                    when {
                        abs(p - a) <= abs(p - b) && abs(p - a) <= abs(p - c) -> a
                        abs(p - b) <= abs(p - c) -> b
                        else -> c
                    }
                }
                else -> 0
            }
            line[i] = (line[i] + add).toByte()
        }
        for (x in 0 until width) {
            fun s(k: Int) = line[x * channels + k].toInt() and 255
            argb[y * width + x] = when (type) {
                3 -> {
                    val index = (line[x * depth / 8].toInt() and 255 shr (8 - depth - x * depth % 8)) and
                        ((1 shl depth) - 1)
                    val opacity = if (index < alpha.size) alpha[index].toInt() and 255 else 255
                    (opacity shl 24) or palette[index]
                }
                6 -> (s(3) shl 24) or (s(0) shl 16) or (s(1) shl 8) or s(2)
                2 -> (255 shl 24) or (s(0) shl 16) or (s(1) shl 8) or s(2)
                4 -> (s(1) shl 24) or (s(0) * 0x010101)
                else -> (255 shl 24) or (s(0) * 0x010101)
            }
        }
        above = line
    }
    return Pixels(width, height, argb)
}
