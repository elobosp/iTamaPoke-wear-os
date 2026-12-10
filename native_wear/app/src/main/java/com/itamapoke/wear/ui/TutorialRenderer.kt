// A page of the gesture tutorial: title, a small drawing, a few lines and the
// page dots.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import com.itamapoke.wear.tutorial.TIP_COUNT
import com.itamapoke.wear.tutorial.tips

private const val ART_Y = 156f
private val LINES = listOf(TextSlot.TipLine0, TextSlot.TipLine1, TextSlot.TipLine2, TextSlot.TipLine3)

internal fun PetRenderer.drawTutorial(c: Canvas, page: Int, language: Int) {
    val tip = tips(language).getOrNull(page) ?: return
    c.drawColor(Palette.bgDay)
    write(c, TextSlot.TipTitle, tip.title)
    when (page) {
        0 -> bezelArt(c)
        1 -> backArt(c)
        2 -> swipeArt(c)
        3 -> touchArt(c)
        4 -> buttonsArt(c)
        else -> cardArt(c)
    }
    tip.lines.zip(LINES).forEach { (line, slot) -> write(c, slot, line, color = Palette.ink) }
    for (i in 0 until TIP_COUNT) {
        val x = TP.cx + (i - (TIP_COUNT - 1) / 2f) * 24f
        fill.color = Palette.ink
        stroke.color = Palette.ink
        stroke.strokeWidth = 2f
        if (i == page) c.drawCircle(x, 398f, 8f, fill) else c.drawCircle(x, 398f, 5f, stroke)
    }
}

private fun PetRenderer.line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) {
    stroke.color = Palette.ink
    stroke.strokeWidth = 6f
    c.drawLine(x1, y1, x2, y2, stroke)
}

/** An arrow of [length] from the middle of the drawing towards [dx], [dy]. */
private fun PetRenderer.arrow(c: Canvas, dx: Float, dy: Float, length: Float) {
    val x = TP.cx + dx * length
    val y = ART_Y + dy * length
    line(c, TP.cx + dx * 14f, ART_Y + dy * 14f, x, y)
    line(c, x, y, x - dx * 14f - dy * 12f, y - dy * 14f - dx * 12f)
    line(c, x, y, x - dx * 14f + dy * 12f, y - dy * 14f + dx * 12f)
}

private fun PetRenderer.ring(c: Canvas, x: Float, y: Float, r: Float) {
    stroke.color = Palette.ink
    stroke.strokeWidth = 6f
    c.drawCircle(x, y, r, stroke)
}

private fun PetRenderer.bezelArt(c: Canvas) {
    ring(c, TP.cx, ART_Y, 44f)
    // Notches of the bezel, and the turn both ways.
    for (i in 0 until 8) {
        val a = i * Math.PI / 4
        val cos = kotlin.math.cos(a).toFloat()
        val sin = kotlin.math.sin(a).toFloat()
        line(c, TP.cx + cos * 34f, ART_Y + sin * 34f, TP.cx + cos * 44f, ART_Y + sin * 44f)
    }
    box.set(TP.cx - 60f, ART_Y - 60f, TP.cx + 60f, ART_Y + 60f)
    stroke.strokeWidth = 5f
    c.drawArc(box, -150f, 120f, false, stroke)
}

private fun PetRenderer.backArt(c: Canvas) {
    ring(c, TP.cx - 30f, ART_Y, 40f)
    // The lower button, pressed twice.
    roundRect(c, TP.cx + 14f, ART_Y + 6f, 18f, 34f, 7f, Palette.ink)
    ring(c, TP.cx + 62f, ART_Y + 4f, 8f)
    ring(c, TP.cx + 62f, ART_Y + 34f, 8f)
}

private fun PetRenderer.swipeArt(c: Canvas) {
    arrow(c, 0f, -1f, 52f)
    arrow(c, 0f, 1f, 52f)
    arrow(c, -1f, 0f, 70f)
    arrow(c, 1f, 0f, 70f)
}

private fun PetRenderer.touchArt(c: Canvas) {
    fill.color = Palette.ink
    c.drawCircle(TP.cx, ART_Y, 14f, fill)
    ring(c, TP.cx, ART_Y, 30f)
    ring(c, TP.cx, ART_Y, 48f)
}

private fun PetRenderer.buttonsArt(c: Canvas) {
    listOf(Icons.food, Icons.play, Icons.light, Icons.clean).forEachIndexed { i, icon ->
        val left = TP.cx - 118f + i * 60f
        roundRect(c, left, ART_Y - 28f, 56f, 56f, 14f, Palette.white)
        outline(c, left, ART_Y - 28f, 56f, 56f, 14f, Palette.ink, 2f)
        drawIcon(c, icon, left + 12f, ART_Y - 16f, 2f)
    }
}

private fun PetRenderer.cardArt(c: Canvas) {
    roundRect(c, TP.cx - 50f, ART_Y - 48f, 100f, 96f, 14f, Palette.white)
    outline(c, TP.cx - 50f, ART_Y - 48f, 100f, 96f, 14f, Palette.ink, 4f)
    for (i in 0 until 3) {
        val y = ART_Y - 22f + i * 24f
        line(c, TP.cx - 30f, y, TP.cx + 30f, y)
    }
}
