package com.itamapoke.wear.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Which of [count] items the bezel has selected. [stepPx] is the rotary
 *  scroll distance of one slot (one bezel click on the watch). */
class FocusRing(val count: Int = 4, private val stepPx: Float = 40f) {
    var index by mutableIntStateOf(0)
    private var pending = 0f

    /** Returns the slots moved, negative for anticlockwise. */
    fun onRotary(deltaPx: Float): Int {
        pending += deltaPx
        val whole = (pending / stepPx).toInt()
        val steps = whole.coerceIn(-count, count)
        // A burst past the cap is dropped rather than replayed later.
        pending = if (steps == whole) pending - steps * stepPx else 0f
        index = (index + steps).mod(count)
        return steps
    }

    fun reset() {
        index = 0
        pending = 0f
    }
}
