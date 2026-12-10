// One species of the Pokedex: portrait, types and cry on the first page, the
// entry text on the second. A port of drawDexDetail in web/dex.js.
package com.itamapoke.wear.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.Layout as TextLayout
import android.text.StaticLayout
import android.text.TextPaint
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.panel.shortHint
import com.itamapoke.wear.dex.Thumb

/** Language codes of the entry files, in tp_set_language's order. */
private val ENTRY_LANGUAGES = listOf("es", "en", "fr", "de", "it", "pt", "ko", "ko")
private val MASTHEAD = rgb565ToArgb(0xD8E4)

/** Where the cry button and the page dots are, for drawing and for touch. */
object DexLayout {
    fun onCry(x: Float, y: Float) = x in 148f..318f && y in 328f..384f
    fun onDots(y: Float) = y in 386f..412f
    fun onBack(y: Float) = y > 412f
}

fun Thumb.toBitmap(): Bitmap = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)

internal fun PetRenderer.drawDexDetail(
    c: Canvas,
    nowMs: Long,
    dex: Int,
    page: Int,
    cryProgress: Float?,
) {
    val registered = Core.tp_dex_registered(dex) != 0
    val caught = Core.tp_dex_caught(dex) != 0
    val known = registered || caught
    val shiny = Core.tp_dex_shiny(dex) != 0

    c.drawColor(Palette.bgDay)
    fill.color = MASTHEAD
    c.drawRect(0f, 0f, TP.screen, 62f, fill)
    write(c, TextSlot.DexNumber, "#%03d".format(java.util.Locale.ROOT, dex), color = Palette.white)
    val name = if (known) Core.tp_dex_name(dex) + (if (shiny) " *" else "") else "???"
    write(c, TextSlot.DexName, name)

    if (page == 0) {
        if (known) typeChips(c, dex)
        portrait(c, nowMs, dex, known, shiny)
        val mark = when {
            registered && caught -> Core.tp_raised_mark_text() + " · " + Core.tp_caught_mark_text()
            registered -> Core.tp_raised_mark_text()
            caught -> Core.tp_caught_mark_text()
            else -> ""
        }
        write(c, TextSlot.DexMark, mark)
        if (known && mons.cry(dex) != null) cryButton(c, cryProgress)
    } else {
        entry(c, dex, known)
    }

    for (i in 0 until 2) {
        val x = TP.cx - 14 + i * 28
        fill.color = if (i == page) Palette.ink else Palette.track
        c.drawCircle(x, 396f, if (i == page) 8f else 7f, fill)
    }
    write(c, TextSlot.DexBack, shortHint(Core.tp_detail_back_text()))
}

private fun PetRenderer.typeChips(c: Canvas, dex: Int) {
    val names = if (Core.tp_language() == 0) TYPE_NAMES_ES else TYPE_NAMES_EN
    val types = listOf(Core.tp_dex_type1(dex), Core.tp_dex_type2(dex))
        .filter { it in 1 until names.size }
    val slots = if (types.size == 2) {
        listOf(TextSlot.DexTypeLeft, TextSlot.DexTypeRight)
    } else {
        listOf(TextSlot.DexTypeOnly)
    }
    types.forEachIndexed { i, type ->
        val slot = slots[i]
        roundRect(c, slot.left, slot.cy - 17, slot.maxWidth, 34f, 14f, mix(TYPE_COLORS[type], Palette.white, 4, 8))
        outline(c, slot.left, slot.cy - 17, slot.maxWidth, 34f, 14f, Palette.ink, 1.5f)
        write(c, slot, names[type], color = Palette.ink)
    }
}

/** The idle animation for a species we know; otherwise its dark shape. */
private fun PetRenderer.portrait(c: Canvas, nowMs: Long, dex: Int, known: Boolean, shiny: Boolean) {
    val sprite = if (known) mons.sprite(dex, shiny) else null
    if (sprite != null) {
        drawGrounded(c, sprite, TP.cx, 288f, Act.idle, nowMs, maxScale = 4)
        return
    }
    val thumb = mons.thumbs()?.thumb(dex, silhouette = !known)
    if (thumb == null) {
        write(c, TextSlot.DexUnknown, "?")
        return
    }
    val scale = maxOf(1, 120 / maxOf(thumb.width, thumb.height)).toFloat()
    val left = TP.cx - thumb.width * scale / 2
    val top = 230f - thumb.height * scale / 2
    box.set(left, top, left + thumb.width * scale, top + thumb.height * scale)
    c.drawBitmap(thumb.toBitmap(), null, box, pixels)
}

private fun PetRenderer.cryButton(c: Canvas, progress: Float?) {
    roundRect(c, 158f, 336f, 150f, 40f, 20f, Palette.white)
    if (progress != null && progress > 0f) {
        roundRect(c, 160f, 338f, 146f * progress, 36f, 18f, mix(MASTHEAD, Palette.white, 5, 8))
    }
    outline(c, 158f, 336f, 150f, 40f, 20f, Palette.ink, 2f)
    fill.color = Palette.ink
    if (progress != null) {
        c.drawRect(224f, 345f, 230f, 367f, fill)
        c.drawRect(236f, 345f, 242f, 367f, fill)
    } else {
        val path = android.graphics.Path().apply {
            moveTo(224f, 345f)
            lineTo(224f, 367f)
            lineTo(244f, 356f)
            close()
        }
        c.drawPath(path, fill)
    }
}

private fun PetRenderer.entry(c: Canvas, dex: Int, known: Boolean) {
    roundRect(c, 62f, 120f, 342f, 262f, 16f, Palette.white)
    outline(c, 62f, 120f, 342f, 262f, 16f, Palette.ink, 2f)
    val language = ENTRY_LANGUAGES.getOrElse(Core.tp_language()) { "en" }
    val text = if (known) mons.entry(dex, language) else null
    if (text == null) {
        write(c, TextSlot.DexUnknown, if (known) "—" else "???")
        return
    }
    val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
        color = Palette.ink
    }
    // Eight lines of 24 units: the longest entries are cut with an ellipsis.
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, 314)
        .setAlignment(TextLayout.Alignment.ALIGN_CENTER)
        .setMaxLines(8)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    c.save()
    c.translate(76f, 251f - layout.height / 2f)
    layout.draw(c)
    c.restore()
}
