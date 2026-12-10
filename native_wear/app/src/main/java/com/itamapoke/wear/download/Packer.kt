// SpriteCollab's sheets into the TPK2 files the watch reads, and their
// thumbnail atlas: ports of upstream/tools/pack_pmd.py and make_thumbs.py,
// byte for byte (PackerTest holds them to it).
package com.itamapoke.wear.download

import com.itamapoke.wear.assets.Tpk2
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

class Pixels(val width: Int, val height: Int, val argb: IntArray)

/** [sheet] names the "<sheet>-Anim.png" holding the frames. */
class Anim(val width: Int, val height: Int, val durations: List<Int>, val sheet: String)

/** Action id, animation and which row of the sheet faces the right way. */
private class Action(val id: Int, val anim: String, val row: Int)

private val ACTIONS = listOf(
    Action(0, "Idle", 0), Action(1, "Walk", 6), Action(2, "Walk", 2), Action(3, "Sleep", 0),
    Action(4, "Eat", 0), Action(5, "Hurt", 0), Action(6, "Attack", 0), Action(7, "Pose", 0),
    Action(8, "Hop", 0), Action(9, "Nod", 0), Action(10, "DeepBreath", 0), Action(11, "Sit", 0),
)
private const val SLOW = 1.4  // PMD's own pace feels rushed here
private const val MIN_MS = 70
private const val ALPHA_MIN = 128
private const val MAX_FRAMES = 24
private const val MAX_COLORS = 255
private const val TRANSPARENT = 0xFF.toByte()
private const val CELL = 40

private fun Element.child(name: String): String? =
    getElementsByTagName(name).item(0)?.textContent?.trim()

fun parseAnims(xml: ByteArray): Map<String, Anim> {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(ByteArrayInputStream(xml))
    val nodes = document.getElementsByTagName("Anim")
    val anims = HashMap<String, Anim>()
    val copies = LinkedHashMap<String, String>()
    for (i in 0 until nodes.length) {
        val node = nodes.item(i) as Element
        val name = node.child("Name") ?: continue
        val width = node.child("FrameWidth")?.toIntOrNull()
        val height = node.child("FrameHeight")?.toIntOrNull()
        if (width == null || height == null) {
            node.child("CopyOf")?.let { copies[name] = it }
            continue
        }
        val durations = node.getElementsByTagName("Duration")
        anims[name] = Anim(
            width, height,
            (0 until durations.length).map { durations.item(it).textContent.trim().toInt() },
            name,
        )
    }
    for ((name, original) in copies) anims[original]?.let { anims[name] = it }
    return anims
}

/** Colours met so far, shared by every action of one creature. */
private class Palette {
    val colors = ArrayList<Int>()
    private val indexes = LinkedHashMap<Int, Int>()

    fun index(rgb: Int): Int = indexes[rgb] ?: run {
        val index = if (colors.size < MAX_COLORS) {
            colors.add(rgb)
            colors.size - 1
        } else {
            indexes.getValue(indexes.keys.minByOrNull { distance(it, rgb) }!!)
        }
        indexes[rgb] = index
        index
    }

    private fun distance(a: Int, b: Int) = (0..16 step 8).sumOf {
        val d = (a shr it and 255) - (b shr it and 255)
        d * d
    }
}

private class Packed(val id: Int, val w: Int, val h: Int, val ms: List<Int>, val data: ByteArray)

private fun packAction(action: Action, anim: Anim, image: Pixels, palette: Palette): Packed? {
    val frames = minOf(anim.durations.size, image.width / anim.width, MAX_FRAMES)
    if (anim.width !in 1..255 || anim.height !in 1..255 || frames == 0) return null
    val row = if (image.height / anim.height > action.row) action.row else 0
    val top = row * anim.height
    val data = ByteArray(anim.width * anim.height * frames)
    var at = 0
    for (frame in 0 until frames) {
        for (y in top until top + anim.height) {
            for (x in frame * anim.width until (frame + 1) * anim.width) {
                val pixel = if (y < image.height) image.argb[y * image.width + x] else 0
                data[at++] = if (pixel ushr 24 < ALPHA_MIN) {
                    TRANSPARENT
                } else {
                    palette.index(pixel and 0xFFFFFF).toByte()
                }
            }
        }
    }
    val ms = anim.durations.take(frames)
        .map { maxOf(MIN_MS, Math.rint(it * 1000 / 60.0 * SLOW).toInt()) }
    return Packed(action.id, anim.width, anim.height, ms, data)
}

private fun ByteArrayOutputStream.u16(value: Int) {
    write(value and 255)
    write(value shr 8 and 255)
}

private fun ByteArrayOutputStream.ascii(text: String) = write(text.toByteArray(Charsets.US_ASCII))

private fun rgb565(rgb: Int) =
    (rgb shr 19 shl 11) or (rgb shr 10 and 63 shl 5) or (rgb shr 3 and 31)

/** Null without an Idle animation: there is nothing to show. */
fun packSprite(anims: Map<String, Anim>, sheet: (String) -> Pixels?): ByteArray? {
    val palette = Palette()
    val images = HashMap<String, Pixels?>()
    val packed = ACTIONS.mapNotNull { action ->
        val anim = anims[action.anim] ?: return@mapNotNull null
        val image = images.getOrPut(anim.sheet) { sheet(anim.sheet) } ?: return@mapNotNull null
        packAction(action, anim, image, palette)
    }
    if (packed.none { it.id == 0 }) return null
    return ByteArrayOutputStream().apply {
        ascii("TPK2")
        write(packed.size)
        u16(palette.colors.size)
        palette.colors.forEach { u16(rgb565(it)) }
        for (action in packed) {
            write(action.id)
            write(action.w)
            write(action.h)
            write(action.ms.size)
            action.ms.forEach { u16(it) }
            write(action.data)
        }
    }.toByteArray()
}

/** The first idle frame shrunk to fit a 40-pixel cell, with its own palette. */
private fun thumbBlob(sprite: ByteArray): ByteArray? {
    val idle = Tpk2.parse(sprite)?.actions?.get(0) ?: return null
    val scale = minOf(CELL.toDouble() / idle.w, CELL.toDouble() / idle.h, 1.0)
    val w = maxOf(1, Math.rint(idle.w * scale).toInt())
    val h = maxOf(1, Math.rint(idle.h * scale).toInt())
    val used = LinkedHashMap<Int, Int>()
    val data = ByteArray(w * h)
    for (y in 0 until h) {
        val sy = if (scale < 1) minOf(idle.h - 1, (y / scale).toInt()) else y
        for (x in 0 until w) {
            val sx = if (scale < 1) minOf(idle.w - 1, (x / scale).toInt()) else x
            val index = idle.pixels[sy * idle.w + sx]
            data[y * w + x] = if (index == TRANSPARENT) {
                TRANSPARENT
            } else {
                // The sprite's palette is RGB565 from byte 7.
                val at = 7 + (index.toInt() and 255) * 2
                val color = (sprite[at].toInt() and 255) or (sprite[at + 1].toInt() and 255 shl 8)
                used.getOrPut(color) { used.size }.toByte()
            }
        }
    }
    return ByteArrayOutputStream().apply {
        write(w)
        write(h)
        write(used.size)
        used.keys.forEach { u16(it) }
        write(data)
    }.toByteArray()
}

/** The atlas for species 1..[count]; those without a sprite get no entry. */
fun buildThumbs(count: Int, sprite: (Int) -> ByteArray?): ByteArray {
    val blobs = (1..count).map { dex -> sprite(dex)?.let { thumbBlob(it) } }
    return ByteArrayOutputStream().apply {
        ascii("TPTH")
        u16(count)
        var offset = 6 + 4 * count
        for (blob in blobs) {
            val at = if (blob == null) 0 else offset
            u16(at and 0xFFFF)
            u16(at ushr 16)
            offset += blob?.size ?: 0
        }
        blobs.forEach { if (it != null) write(it) }
    }.toByteArray()
}
