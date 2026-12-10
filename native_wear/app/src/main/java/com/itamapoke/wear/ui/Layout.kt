// Where everything goes in the 466-unit square the whole app is drawn in
// (the coordinate space of TamaPoke and web/main.js). The watch is round, so
// text lives in slots that LayoutTest keeps inside the visible circle.
package com.itamapoke.wear.ui

import kotlin.math.hypot

object TP {
    const val screen = 466f
    const val cx = 233f
    const val cy = 233f
    const val petCY = 202f
    const val petGround = 304f
    const val horizon = 232f
    const val btnHalf = 26f

    const val panelTop = 305f
    const val barWidth = 100f
    const val barHeight = 18f

    const val rowLeft = 70f
    const val rowWidth = 326f
    const val rowTop = 120f
    const val rowHeight = 72f
    const val rowGap = 14f
    const val rows = 3

    const val pillLeft = 310f
    const val pillTop = 84f
    const val pillWidth = 84f
    const val pillHeight = 34f

    const val foodLeft = 101f
    const val foodTop = 288f
    const val foodColumn = 66f
    const val foodHeight = 64f
}

/** The four buttons under the pet, in bezel focus order. */
enum class Action(val x: Float, val y: Float) {
    Feed(140f, 390f), Play(202f, 404f), Light(264f, 404f), Clean(326f, 390f)
}

/** A line of text: [left]..left+[maxWidth], centred vertically on [cy].
 *  [minChars] is the longest string it must hold at the smallest size. */
enum class TextSlot(
    val left: Float,
    val cy: Float,
    val maxWidth: Float,
    val role: TextRole,
    val minChars: Int,
) {
    Header(93f, 66f, 280f, TextRole.Title, 12),
    Status(53f, 104f, 360f, TextRole.Status, 20),
    EggRarity(63f, 334f, 340f, TextRole.Value, 18),
    Pokedex(63f, 366f, 340f, TextRole.Value, 18),
    StarterTitle(93f, 66f, 280f, TextRole.Title, 16),
    Generation(173f, 100f, 120f, TextRole.Hint, 6),
    Language(314f, 101f, 76f, TextRole.ButtonLabel, 4),
    BarTopLeft(62f, 319f, 56f, TextRole.Label, 3),
    BarTopRight(240f, 319f, 56f, TextRole.Label, 3),
    BarBottomLeft(62f, 345f, 56f, TextRole.Label, 3),
    BarBottomRight(240f, 345f, 56f, TextRole.Label, 3),
    Starter0(152f, 156f, 238f, TextRole.Status, 10),
    Starter1(152f, 242f, 238f, TextRole.Status, 10),
    Starter2(152f, 328f, 238f, TextRole.Status, 10),
    FallbackName(93f, 264f, 280f, TextRole.Status, 10),
    Sleeping(310f, 140f, 60f, TextRole.Status, 2),
}

object Layout {
    /** Nothing smaller is readable on the watch. */
    const val minTextUnits = 22f

    /** Wider than the 52-unit button: a fingertip on a watch is not precise. */
    private const val HIT_RADIUS = 36f

    fun textSize(role: TextRole): Float = when (role) {
        TextRole.Title -> 34f
        TextRole.Status -> 28f
        TextRole.Label, TextRole.Value, TextRole.ButtonLabel -> 24f
        TextRole.Hint, TextRole.TypeChip -> 22f
    }

    fun hitTest(x: Float, y: Float): Action? =
        Action.values()
            .minByOrNull { hypot(x - it.x, y - it.y) }
            ?.takeIf { hypot(x - it.x, y - it.y) <= HIT_RADIUS }

    /** Column of the food menu: 0..2 are berries, 3 is candy. */
    fun foodAt(x: Float, y: Float): Int? {
        val inside = x >= TP.foodLeft && x <= TP.foodLeft + 4 * TP.foodColumn &&
            y >= TP.foodTop && y <= TP.foodTop + TP.foodHeight
        return if (inside) ((x - TP.foodLeft) / TP.foodColumn).toInt().coerceAtMost(3) else null
    }

    fun starterRowTop(row: Int): Float = TP.rowTop + row * (TP.rowHeight + TP.rowGap)

    fun starterRowAt(x: Float, y: Float): Int? {
        if (x < TP.rowLeft || x > TP.rowLeft + TP.rowWidth) return null
        return (0 until TP.rows).firstOrNull {
            y >= starterRowTop(it) && y <= starterRowTop(it) + TP.rowHeight
        }
    }

    /** Shrinks [text] to fit, never below [minTextUnits], then cuts it. */
    fun fitText(
        text: String,
        size: Float,
        maxWidth: Float,
        measure: (String, Float) -> Float,
    ): Pair<String, Float> {
        var s = size
        while (s > minTextUnits && measure(text, s) > maxWidth) s = (s - 1f).coerceAtLeast(minTextUnits)
        if (measure(text, s) <= maxWidth) return text to s
        var keep = text.length - 1
        while (keep > 0 && measure(text.take(keep) + "…", s) > maxWidth) keep--
        return text.take(keep) + "…" to s
    }
}
