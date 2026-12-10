// The idle backdrop: a port of web/scene.js (itself Quique Tortosa's
// drawScene/drawClouds, MIT: https://github.com/socquique/TamaPoke).
// Sky from the real clock, ground from the species' biome. The scene is
// produced as a list of draw operations so SceneTest can compare it with
// what the JS draws; colours stay in RGB565 so gradients match exactly.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

private const val SCREEN = 466
private const val HORIZON = 232

class SceneOp(val shape: Shape, val color: Int, vararg val args: Int) {
    enum class Shape { rect, circle, tri, rrect }

    override fun toString() = "$shape ${args.joinToString(" ")} $color"
}

object Scene {
    private fun c565(r: Int, g: Int, b: Int) = ((r shr 3) shl 11) or ((g shr 2) shl 5) or (b shr 3)

    /** Blend in 565 space; integer division truncates toward zero, as upstream. */
    private fun lerp565(a: Int, b: Int, i: Int, n: Int): Int {
        if (n <= 0) return a
        fun mix(from: Int, to: Int) = from + (to - from) * i / n
        val r = mix((a shr 11) and 31, (b shr 11) and 31)
        val g = mix((a shr 5) and 63, (b shr 5) and 63)
        val bl = mix(a and 31, b and 31)
        return (r shl 11) or (g shl 5) or bl
    }

    // meadow, beach, forest, volcano, mountain, snow
    private val soils = intArrayOf(
        c565(0x7e, 0xc0, 0x7f), c565(0xdc, 0xca, 0x94), c565(0x4f, 0x8a, 0x55),
        c565(0x8a, 0x55, 0x44), c565(0xa8, 0x90, 0x6a), c565(0xe6, 0xee, 0xf5),
    )

    private val stars = arrayOf(
        120 to 140, 330 to 120, 370 to 210, 95 to 230, 280 to 90, 160 to 95,
    )

    fun isNight(hour: Int, sleeping: Boolean): Boolean = sleeping || hour < 6 || hour >= 20

    fun ops(biome: Int, nowMs: Long, hour: Int, night: Boolean): List<SceneOp> {
        val out = ArrayList<SceneOp>(64)
        fun rect(x: Int, y: Int, w: Int, h: Int, c: Int) {
            out += SceneOp(SceneOp.Shape.rect, c, x, y, w, h)
        }
        fun circle(x: Int, y: Int, r: Int, c: Int) {
            out += SceneOp(SceneOp.Shape.circle, c, x, y, r)
        }
        fun tri(x0: Int, y0: Int, x1: Int, y1: Int, x2: Int, y2: Int, c: Int) {
            out += SceneOp(SceneOp.Shape.tri, c, x0, y0, x1, y1, x2, y2)
        }
        val white = 0xFFFF

        val (top, bottom) = when {
            night -> c565(0x0c, 0x12, 0x24) to c565(0x1e, 0x26, 0x46)
            hour < 8 -> c565(0xd1, 0x6a, 0x86) to c565(0xf3, 0xb8, 0x7c)   // dawn
            hour < 18 -> c565(0x8f, 0xc8, 0xea) to c565(0xdc, 0xee, 0xe6)  // day
            else -> c565(0xc7, 0x5a, 0x4a) to c565(0xf0, 0xae, 0x64)       // dusk
        }

        // sky, in 8px bands
        for (y in 0 until HORIZON step 8) rect(0, y, SCREEN, 8, lerp565(top, bottom, y, HORIZON))

        // sun or moon
        when {
            night -> {
                circle(360, 78, 24, c565(0xe8, 0xee, 0xf5))
                circle(370, 72, 22, lerp565(top, bottom, 78, HORIZON))  // carve a crescent
                for ((x, y) in stars) rect(x, y, 4, 4, white)
            }
            hour < 18 -> {
                circle(360, 84, 26, if (hour < 8) c565(0xff, 0xd9, 0x8a) else c565(0xff, 0xe7, 0x9f))
                val cloud = c565(0xff, 0xff, 0xff)
                for (k in 0 until 2) {
                    val x = ((nowMs / 50 + k * 250) % 560).toInt() - 40
                    val y = 70 + k * 34
                    circle(x, y, 16, cloud)
                    circle(x + 18, y + 3, 13, cloud)
                    circle(x - 15, y + 4, 12, cloud)
                }
            }
            else -> circle(233, HORIZON - 6, 34, c565(0xff, 0xf1, 0xc8))  // setting sun
        }

        var soil = soils[if (biome in soils.indices) biome else 0]
        if (night) soil = lerp565(soil, c565(0x16, 0x1c, 0x30), 9, 16)

        // beach: a strip of sea above the sand
        if (biome == 1) {
            val sea = if (night) c565(0x1c, 0x34, 0x52) else c565(0x4f, 0x96, 0xc4)
            val foam = if (night) c565(0x3a, 0x58, 0x78) else c565(0xbf, 0xe6, 0xf5)
            rect(0, HORIZON - 26, SCREEN, 26, sea)
            for (i in 0 until 3) {
                val y = HORIZON - 22 + i * 7
                rect(60 + ((nowMs / 60 + i * 30) % 60).toInt(), y, 26, 2, foam)
                rect(300 - ((nowMs / 60 + i * 20) % 60).toInt(), y, 26, 2, foam)
            }
        }

        // ground
        rect(0, HORIZON, SCREEN, SCREEN - HORIZON, soil)
        val hillTint = if (night) c565(0x0c, 0x12, 0x24) else c565(0xff, 0xff, 0xff)
        out += SceneOp(
            SceneOp.Shape.rrect, lerp565(soil, hillTint, 3, 16),
            -60, HORIZON - 14, 586, 60, 30,
        )

        // biome detail
        val dark = lerp565(soil, c565(0x10, 0x18, 0x20), if (night) 11 else 7, 16)
        when (biome) {
            2 -> for (x in intArrayOf(60, 150, 360, 416)) {  // forest: conifers
                tri(x, HORIZON - 46, x - 16, HORIZON, x + 16, HORIZON, dark)
                tri(x, HORIZON - 60, x - 12, HORIZON - 28, x + 12, HORIZON - 28, dark)
            }
            3 -> {  // volcano: rocks and embers
                tri(70, HORIZON, 40, HORIZON + 30, 100, HORIZON + 30, dark)
                tri(400, HORIZON + 4, 372, HORIZON + 30, 430, HORIZON + 30, dark)
                if (!night) {
                    for (e in 0 until 4) {
                        rect(120 + e * 70, HORIZON + 8 + (e % 2) * 6, 4, 4, c565(0xff, 0x9b, 0x3a))
                    }
                }
            }
            4 -> {  // mountain: peaks on the skyline
                tri(140, HORIZON - 50, 60, HORIZON, 220, HORIZON, dark)
                tri(330, HORIZON - 38, 250, HORIZON, 410, HORIZON, dark)
            }
            5 -> if (!night) {  // snow: falling flakes, day only
                for (f in 0 until 10) {
                    val x = ((f * 53 + nowMs / 40) % 466).toInt()
                    val y = ((f * 90 + nowMs / 18) % HORIZON).toInt()
                    rect(x, y, 3, 3, white)
                }
            }
            0 -> for (x in intArrayOf(80, 175, 300, 395)) {  // meadow: tufts
                for (b in -1..1) rect(x + b * 5, HORIZON + 6, 2, 8 + if (b == 0) 4 else 0, dark)
            }
        }
        return out
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Rectangles abut (sky bands); once scaled to the screen, antialiased
    // edges would leave a faint seam between each pair.
    // Lazy: unit tests load Scene without a real Paint behind it.
    private val hardPaint by lazy { Paint().apply { isAntiAlias = false } }  // on by default
    private val path = Path()

    /** Fills the 466x466 scene; the caller has already scaled [c] to that. */
    fun draw(c: Canvas, nowMs: Long, hour: Int, night: Boolean, biome: Int) {
        for (op in ops(biome, nowMs, hour, night)) {
            paint.color = rgb565ToArgb(op.color)
            hardPaint.color = paint.color
            val a = op.args
            when (op.shape) {
                SceneOp.Shape.rect -> c.drawRect(
                    a[0].toFloat(), a[1].toFloat(), (a[0] + a[2]).toFloat(), (a[1] + a[3]).toFloat(), hardPaint,
                )
                SceneOp.Shape.circle ->
                    c.drawCircle(a[0].toFloat(), a[1].toFloat(), a[2].toFloat(), paint)
                SceneOp.Shape.tri -> {
                    path.rewind()
                    path.moveTo(a[0].toFloat(), a[1].toFloat())
                    path.lineTo(a[2].toFloat(), a[3].toFloat())
                    path.lineTo(a[4].toFloat(), a[5].toFloat())
                    path.close()
                    c.drawPath(path, paint)
                }
                SceneOp.Shape.rrect -> c.drawRoundRect(
                    a[0].toFloat(), a[1].toFloat(), (a[0] + a[2]).toFloat(), (a[1] + a[3]).toFloat(),
                    a[4].toFloat(), a[4].toFloat(), paint,
                )
            }
        }
    }
}
