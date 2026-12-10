package com.itamapoke.wear.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Starter picker position: the page on show and, once the bezel has been
 *  used, the starter it points at. [ring] has one slot per starter. */
class StarterCursor(private val ring: FocusRing) {
    private var shown by mutableStateOf(false)
    var page by mutableIntStateOf(0)
        private set

    /** Null until the bezel moves: choosing cannot be undone, so the button
     *  must do nothing on a screen the player has not touched. */
    val selected: Int?
        get() = if (shown) ring.index else null

    fun rotate(deltaPx: Float) {
        if (!shown) {
            shown = true  // the first click only shows where we are
            return
        }
        ring.onRotary(deltaPx)
        page = ring.index / TP.rows
    }

    fun showPage(target: Int) {
        if (target == page) return
        page = target
        ring.index = target * TP.rows
    }
}
