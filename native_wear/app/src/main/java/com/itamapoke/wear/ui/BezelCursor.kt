package com.itamapoke.wear.ui

/** The bezel's selection, showing only while the bezel is in use, so that a
 *  tap on the creature stays a caress the rest of the time. While it shows, a
 *  tap off the buttons confirms it (the bezel has no click). */
class BezelCursor(val ring: FocusRing, private val holdMs: Long = 5_000) {
    private var shownUntil = 0L

    fun rotate(deltaPx: Float, nowMs: Long) {
        // The first click only shows where the focus is.
        if (nowMs < shownUntil) ring.onRotary(deltaPx)
        show(nowMs)
    }

    fun show(nowMs: Long) {
        shownUntil = nowMs + holdMs
    }

    fun hide() {
        shownUntil = 0
    }

    fun focused(nowMs: Long): Int? = if (nowMs < shownUntil) ring.index else null
}
