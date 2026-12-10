// The list screens (menu, card, expedition, settings) as a stack: which one
// is up, which row the bezel is on, and where back goes.
package com.itamapoke.wear.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.itamapoke.wear.ui.FocusRing

enum class Screen {
    Menu, Card, Profile, Personality, Daily, Box, Battle, Medals, Progress,
    Expedition, TrainChoice, Settings,
}

class Panels(stepPx: Float) {
    private val stack = mutableStateListOf<Screen>()
    private val left = mutableListOf<Int>()  // the selection under each screen
    private val ring = FocusRing(1, stepPx)
    private var rows = Int.MAX_VALUE

    val screen: Screen?
        get() = stack.lastOrNull()
    val isOpen: Boolean
        get() = stack.isNotEmpty()

    var selected by mutableStateOf(0)
        private set

    /** Changes when something on screen may have, so the list is read again. */
    var version by mutableStateOf(0)
        private set

    fun touch() {
        version++
    }

    fun open(screen: Screen) {
        close()
        stack += screen
    }

    fun push(screen: Screen) {
        left += selected
        stack += screen
        selected = 0
        rows = Int.MAX_VALUE
    }

    fun back() {
        if (!isOpen) return
        stack.removeAt(stack.lastIndex)
        selected = left.removeLastOrNull() ?: 0
        rows = Int.MAX_VALUE
    }

    fun close() {
        stack.clear()
        left.clear()
        selected = 0
        rows = Int.MAX_VALUE
    }

    /** The screen has [rows] rows now. */
    fun fit(rows: Int) {
        this.rows = rows
        selected = selected.coerceIn(0, maxOf(0, rows - 1))
    }

    fun rotate(delta: Float, rows: Int = this.rows) {
        if (rows <= 0 || rows == Int.MAX_VALUE) return
        ring.resize(rows)
        ring.index = selected.coerceIn(0, rows - 1)
        ring.onRotary(delta)
        selected = ring.index
    }

    /** A finger scrolled the list to [row]. */
    fun select(row: Int) {
        selected = if (rows == Int.MAX_VALUE) row else row.coerceIn(0, maxOf(0, rows - 1))
    }
}
