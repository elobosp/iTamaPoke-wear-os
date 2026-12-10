// Soap suds over the creature after CLEAN, a port of the bath in
// web/behaviour.js. The pet is only washed once they are gone.
package com.itamapoke.wear.ui

const val BATH_MS = 3_000L

class Bubble(val x: Float, val y: Float, val r: Float, val phase: Int)

class Bath(private val random: (Int) -> Int) {
    private var until = 0L
    var bubbles: List<Bubble> = emptyList()
        private set

    /** False if a bath is already running. */
    fun start(nowMs: Long, petX: Float): Boolean {
        if (until != 0L) return false
        until = nowMs + BATH_MS
        bubbles = List(14) {
            Bubble(
                x = petX - 70 + random(140),
                y = TP.petGround - random(150),
                r = 8f + random(16),
                phase = random(64),
            )
        }
        return true
    }

    fun remaining(nowMs: Long): Long = (until - nowMs).coerceAtLeast(0)

    /** Ends a bath that is running, for when nobody will see the rest of it. */
    fun flush(): Boolean = (until != 0L).also { until = 0 }

    /** True exactly once, when the suds are over. */
    fun finished(nowMs: Long): Boolean {
        if (until == 0L || nowMs <= until) return false
        until = 0
        return true
    }
}
