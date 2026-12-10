// The things the idle screen asks the player: the big button for an ending or
// an evolution, and the dialog that confirms it.
package com.itamapoke.wear.ui

enum class Cta { Evolve, Farewell, Runaway }

enum class Dialog { Evolve, Farewell, Release }

/** Same precedence as web/ceremony.js. */
fun ctaFor(wantsEvolve: Boolean, canRunaway: Boolean, wantsFarewell: Boolean): Cta? = when {
    wantsEvolve -> Cta.Evolve
    canRunaway -> Cta.Runaway
    wantsFarewell -> Cta.Farewell
    else -> null
}
