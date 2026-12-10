// Evolution, farewell, runaway and release animations, a port of
// web/ceremony.js.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.itamapoke.wear.assets.Tpk2
import com.itamapoke.wear.assets.Tpk2Sprite
import com.itamapoke.wear.core.Core
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RUNAWAY = 2
private const val GROUND = TP.petGround
private val silhouettePaint = Paint().apply {
    isFilterBitmap = false
    colorFilter = PorterDuffColorFilter(0xFF1A1A1A.toInt(), PorterDuff.Mode.SRC_IN)
}

internal fun PetRenderer.drawCeremony(c: Canvas, nowMs: Long, hour: Int) {
    if (Core.tp_evolving_now() != 0) drawEvolving(c, nowMs, hour) else drawEnding(c, nowMs, hour)
}

private fun PetRenderer.drawEvolving(c: Canvas, nowMs: Long, hour: Int) {
    val species = Core.tp_species_id()
    Scene.draw(c, nowMs, hour, Scene.isNight(hour, false), Core.tp_dex_biome(species))
    val t = Core.tp_evolve_progress()
    val cx = TP.cx
    val cy = GROUND - 96

    stroke.color = Palette.white
    stroke.strokeWidth = 2f
    val halo = 36 + t * 150 + 8 * sin(nowMs * 0.02).toFloat()
    for (k in 0 until 4) {
        val r = halo - k * 7
        if (r > 0) c.drawCircle(cx, cy, r, stroke)
    }
    for (i in 0 until 12) {
        val angle = nowMs * 0.004 + i * (PI / 6)
        val length = 90 + 70 * (0.5 + 0.5 * sin(nowMs * 0.012 + i))
        c.drawLine(cx, cy, cx + (cos(angle) * length).toFloat(), cy + (sin(angle) * length).toFloat(), stroke)
    }

    // Flickers faster as it goes, then holds.
    val period = maxOf(60 + 220 * (1 - t), 1f)
    if (t < 0.9f || (nowMs / period) % 2 < 1) drawSilhouette(c, petSprite(), cx)

    for (i in 0 until 10) {
        val angle = i * (PI / 5) + t * 4.0
        val d = (nowMs / 14 + i * 33) % 200
        val x = cx + (cos(angle) * d).toFloat()
        val y = cy + (sin(angle) * d).toFloat()
        fill.color = if (i % 2 == 1) SPARK else Palette.white
        c.drawRect(x - 2, y - 2, x + 3, y + 3, fill)
    }
    if (t > 0.9f) {
        fill.color = Palette.white
        c.drawCircle(cx, cy, maxOf(300 * (t - 0.9f) / 0.1f, 0f), fill)
    }
}

private fun PetRenderer.drawEnding(c: Canvas, nowMs: Long, hour: Int) {
    val panic = Core.tp_ceremony() == RUNAWAY
    val species = Core.tp_species_id()
    // A runaway happens under a night sky.
    Scene.draw(c, nowMs, hour, panic || Scene.isNight(hour, false), Core.tp_dex_biome(species))
    val t = Core.tp_ceremony_progress()
    var x = TP.cx
    val act: Int
    var hidden = false

    if (panic) {
        stroke.color = RAIN
        stroke.strokeWidth = 2f
        for (i in 0 until 46) {
            val rx = (i * 47 + nowMs / 3) % TP.screen.toInt()
            val ry = (i * 91 + nowMs / 2) % 470
            c.drawLine(rx.toFloat(), ry.toFloat(), rx - 3f, ry + 12f, stroke)
        }
        if (t < 0.30f) {
            act = Act.hurt
            x = TP.cx + 4 * sin(nowMs * 0.04).toFloat()
        } else {
            act = Act.walkL
            x = TP.cx - (t - 0.30f) / 0.70f * (TP.cx + 120)
            hidden = t > 0.6f && (nowMs / 160) % 2 == 0L
        }
    } else {
        stroke.color = HALO
        stroke.strokeWidth = 3f
        for (k in 0 until 4) {
            c.drawCircle(TP.cx, GROUND - 96, 60 + k * 34 + 10 * sin(nowMs * 0.02).toFloat(), stroke)
        }
        for (i in 0 until 16) {
            val px = ((i * 71 + 28) % TP.screen.toInt()).toFloat()
            val py = 410f - (nowMs / 8 + i * 70) % 360
            if (py < 30) continue
            if (i % 4 == 0) {
                drawIcon(c, Icons.heart, px - 8, py - 8, 1f)
            } else {
                fill.color = if (i % 2 == 1) HALO else ROSE
                c.drawRect(px, py, px + 5, py + 5, fill)
            }
        }
        if (t < 0.45f) {
            act = Act.pose
        } else {
            act = Act.walkR
            x = TP.cx + (t - 0.45f) / 0.55f * (TP.cx + 140)
        }
    }

    // Only a runaway's blink frames are a silhouette.
    val sprite = petSprite()
    if (hidden) drawSilhouette(c, sprite, x) else drawGrounded(c, sprite, x, GROUND, act, nowMs)
    if (!panic && Core.tp_show_heart() != 0) drawIcon(c, Icons.heart, x + 50, GROUND - 190, 2f)
    if (panic && t < 0.55f) {
        val y = GROUND - 150 + (nowMs / 6) % 40
        fill.color = TEAR
        c.drawRect(x + 6, y, x + 10, y + 8, fill)
    }

    write(c, TextSlot.Header, Core.tp_name(), panic, plate = true)
    write(c, TextSlot.Status, Core.tp_ceremony_message(), panic, plate = true)
}

/** The creature in [wanted] pose with its feet on [ground] at [x]. */
internal fun PetRenderer.drawGrounded(
    c: Canvas,
    sprite: Tpk2Sprite?,
    x: Float,
    ground: Float,
    wanted: Int,
    nowMs: Long,
    maxScale: Int = 5,
) {
    val act = if (sprite?.has(wanted) == true) wanted else Act.idle
    val a = sprite?.actions?.get(act) ?: return
    val bitmap = bitmapOf(sprite, act, Tpk2.frameIndexAt(a, nowMs, true)) ?: return
    val scale = minOf(Tpk2.scaleFor(sprite, a), maxScale).toFloat()
    val left = x - a.w * scale / 2
    val top = ground - (if (a.base > 0) a.base else a.h) * scale
    box.set(left, top, left + a.w * scale, top + a.h * scale)
    c.drawBitmap(bitmap, null, box, pixels)
}

private fun PetRenderer.drawSilhouette(c: Canvas, sprite: Tpk2Sprite?, x: Float) {
    val a = sprite?.actions?.get(Act.idle) ?: return
    val bitmap = bitmapOf(sprite, Act.idle, 0) ?: return
    box.set(x - a.w * 1.5f, GROUND - a.h * 3f, x + a.w * 1.5f, GROUND)
    c.drawBitmap(bitmap, null, box, silhouettePaint)
}

private val SPARK = 0xFFFFE070.toInt()
private val HALO = 0xFFFFDF8A.toInt()
private val ROSE = 0xFFFF9AC0.toInt()
private val RAIN = 0xFF6A84B0.toInt()
private val TEAR = 0xFF9AC4E8.toInt()
