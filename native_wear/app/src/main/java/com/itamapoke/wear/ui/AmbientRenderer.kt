// What stays on a dimmed screen: the time, the creature as a still grey shape
// and the bars that need care. Black everywhere else.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.itamapoke.wear.assets.Tpk2
import com.itamapoke.wear.core.Core

private const val BLACK = 0xFF000000.toInt()
private const val TEXT = 0xFFC8C8C8.toInt()
private const val SHAPE = 0xFF5A5A5A.toInt()
private const val FEET = 304f

private val grey = Paint().apply {
    isFilterBitmap = false
    colorFilter = PorterDuffColorFilter(SHAPE, PorterDuff.Mode.SRC_IN)
}

internal fun PetRenderer.drawAmbient(c: Canvas, time: String, shift: Pair<Float, Float>) {
    c.drawColor(BLACK)
    val saved = c.save()
    c.translate(shift.first, shift.second)
    write(c, TextSlot.AmbientTime, time, color = TEXT)
    if (Core.tp_awaiting_starter() == 0) {
        if (Core.tp_is_egg() != 0) {
            stroke.color = SHAPE
            stroke.strokeWidth = 4f
            box.set(TP.cx - 60f, FEET - 150f, TP.cx + 60f, FEET)
            c.drawOval(box, stroke)
        } else {
            shadow(c)
            warnings(c)
        }
    }
    c.restoreToCount(saved)
}

private fun PetRenderer.shadow(c: Canvas) {
    val sprite = petSprite() ?: return
    val a = sprite.actions[Act.idle] ?: return
    val bitmap = bitmapOf(sprite, Act.idle, 0) ?: return
    val scale = Tpk2.scaleFor(sprite, a).toFloat()
    val left = TP.cx - a.w * scale / 2
    val top = FEET - (if (a.base > 0) a.base else a.h) * scale
    box.set(left, top, left + a.w * scale, top + a.h * scale)
    c.drawBitmap(bitmap, null, box, grey)
}

private fun PetRenderer.warnings(c: Canvas) {
    val sleeping = Core.tp_sleeping() != 0
    val low = lowBars(
        listOf(Core.tp_fullness(), Core.tp_joy(), Core.tp_energy(), Core.tp_hygiene()),
        sleeping,
    )
    val note = when {
        sleeping -> "Zzz"
        low.isEmpty() -> return
        else -> "! " + low.joinToString(" ") { Core.tp_bar_label(it) }
    }
    write(c, TextSlot.AmbientNote, note, color = TEXT)
}
