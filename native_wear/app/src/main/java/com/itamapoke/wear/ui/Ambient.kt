// The dimmed, always-on screen: whether it is up, what it warns about and how
// it moves to spare the panel.
package com.itamapoke.wear.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Below this the core calls the pet sad. */
internal const val LOW = 25

private val SHIFTS = listOf(
    0f to 0f, 6f to 0f, 6f to 6f, 0f to 6f, -6f to 6f, -6f to 0f, -6f to -6f, 0f to -6f,
)

/** Indexes of the bars worth a warning; a sleeping pet gets none. */
fun lowBars(stats: List<Int>, sleeping: Boolean): List<Int> =
    if (sleeping) emptyList() else stats.indices.filter { stats[it] < LOW }

/** Where this refresh draws, so no pixel stays lit for good. */
fun burnShift(tick: Int): Pair<Float, Float> = SHIFTS[tick.mod(SHIFTS.size)]

class AmbientState {
    var on by mutableStateOf(false)
        private set

    /** Goes up on every refresh the system asks for. */
    var tick by mutableIntStateOf(0)
        private set
    var burnIn = false
        private set

    fun enter(burnInProtection: Boolean) {
        burnIn = burnInProtection
        on = true
        tick++
    }

    fun update() {
        tick++
    }

    fun exit() {
        on = false
    }
}
