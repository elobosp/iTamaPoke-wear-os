// Where the player is in the Pokedex: the list (with the filter as the slot
// above it) or one species, and what bezel and button do there.
package com.itamapoke.wear.dex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.itamapoke.wear.ui.FocusRing

enum class DexFilter { All, Raised, Caught }

private const val PAGES = 2  // portrait, entry text

class Pokedex(
    private val count: Int,
    private val raised: (Int) -> Boolean,
    private val caught: (Int) -> Boolean,
    stepPx: Float,
) {
    // The list is Compose's, so what it reads has to be observable.
    var isOpen by mutableStateOf(false)
        private set
    var detail by mutableStateOf<Int?>(null)
        private set
    var page by mutableStateOf(0)
        private set
    var filter by mutableStateOf(DexFilter.All)
        private set
    var entries by mutableStateOf(emptyList<Int>())
        private set
    private val ring = FocusRing(1, stepPx)
    private val pages = FocusRing(PAGES, stepPx)

    /** 0 is the filter, then [entries] in order. */
    val selected: Int
        get() = ring.index

    fun dexAt(slot: Int): Int? = entries.getOrNull(slot - 1)

    fun known(dex: Int) = raised(dex) || caught(dex)

    fun open() {
        isOpen = true
        detail = null
        show(DexFilter.All)
        ring.index = if (entries.isEmpty()) 0 else 1
    }

    fun close() {
        isOpen = false
        detail = null
    }

    /** A finger scrolled the list to [slot]. */
    fun select(slot: Int) {
        ring.index = slot.coerceIn(0, entries.size)
    }

    fun openDetail(dex: Int) {
        detail = dex
        page = 0
        pages.reset()
    }

    fun showPage(next: Int) {
        page = next.coerceIn(0, PAGES - 1)
    }

    fun nextFilter() {
        show(DexFilter.values()[(filter.ordinal + 1) % DexFilter.values().size])
        ring.index = 0
    }

    fun rotate(delta: Float) {
        if (detail == null) {
            ring.onRotary(delta)
        } else {
            // Two pages: turn toward a side, do not wrap around.
            val steps = pages.onRotary(delta)
            if (steps != 0) showPage(page + steps)
        }
    }

    /** The button. A species number means: play its cry. */
    fun press(): Int? {
        val shown = detail
        if (shown == null) {
            val dex = dexAt(selected)
            if (dex == null) nextFilter() else openDetail(dex)
            return null
        }
        if (page > 0) {
            showPage(0)
            return null
        }
        return shown.takeIf { known(it) }
    }

    /** One level up. */
    fun back() {
        if (detail != null) detail = null else close()
    }

    private fun show(next: DexFilter) {
        filter = next
        entries = (1..count).filter {
            when (next) {
                DexFilter.All -> true
                DexFilter.Raised -> raised(it)
                DexFilter.Caught -> caught(it)
            }
        }
        ring.resize(entries.size + 1)
    }
}
