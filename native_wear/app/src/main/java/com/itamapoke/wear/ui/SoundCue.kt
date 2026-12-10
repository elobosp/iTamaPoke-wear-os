// Which effect an action of the player makes, as web/main.js plays them. The
// core raises its own (hatch, level up, medals, evolution, goodbyes).
package com.itamapoke.wear.ui

private const val TAP = 0
private const val EAT = 1
private const val HEART = 3

fun soundFor(command: Command, sleeping: Boolean): Int? = when (command) {
    Command.None, Command.CloseMenu -> null
    // The core sounds the evolution or the goodbye itself.
    Command.Accept, Command.Decline, Command.Runaway -> null
    is Command.FeedBerry, Command.FeedCandy -> EAT
    Command.Caress -> if (sleeping) null else HEART
    else -> TAP
}
