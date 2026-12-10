// The gestures tutorial: which page is up and how the watch's controls move
// through it. It counts as seen only once it is closed.
package com.itamapoke.wear.tutorial

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.itamapoke.wear.ui.FocusRing

const val TIP_COUNT = 6

class Tutorial(
    private val seen: () -> Boolean,
    private val markSeen: () -> Unit,
    stepPx: Float,
) {
    /** Null while closed. */
    var page by mutableStateOf<Int?>(null)
        private set
    val open: Boolean
        get() = page != null

    private val ring = FocusRing(TIP_COUNT, stepPx)  // counts the bezel's detents

    fun show() {
        ring.reset()
        page = 0
    }

    fun startIfUnseen() {
        if (!seen()) show()
    }

    /** On from this page; past the last one it closes. */
    fun next() {
        val at = page ?: return
        if (at == TIP_COUNT - 1) skip() else page = at + 1
    }

    /** One page forward or back, stopping at the ends. */
    fun turn(step: Int) {
        val at = page ?: return
        page = (at + step).coerceIn(0, TIP_COUNT - 1)
    }

    fun rotate(delta: Float) {
        if (!open) return
        ring.index = TIP_COUNT / 2  // away from both ends, so a detent never wraps
        ring.onRotary(delta)
        turn(ring.index - TIP_COUNT / 2)
    }

    fun skip() {
        if (!open) return
        page = null
        markSeen()
    }
}
