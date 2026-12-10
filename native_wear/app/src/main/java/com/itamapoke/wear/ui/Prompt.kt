// The things the idle screen asks the player: the big button for an ending or
// an evolution, and the dialog that confirms it.
package com.itamapoke.wear.ui

enum class Cta { Evolve, Farewell, Runaway }

/** Answers sit in two rows, 0 on top. When saying yes loses the pet it goes
 *  below: the top row is under the finger that just opened the question. */
enum class Dialog(val acceptRow: Int) {
    Evolve(0),
    Farewell(1),
    Release(1),
    Runaway(1);

    val safeRow: Int
        get() = 1 - acceptRow

    /** Ceremonies are cancelled by a reload, so time away goes in before. */
    fun startsCeremony(accept: Boolean) = accept && this != Evolve
}

/** Same precedence as web/ceremony.js. */
fun ctaFor(wantsEvolve: Boolean, canRunaway: Boolean, wantsFarewell: Boolean): Cta? = when {
    wantsEvolve -> Cta.Evolve
    canRunaway -> Cta.Runaway
    wantsFarewell -> Cta.Farewell
    else -> null
}
