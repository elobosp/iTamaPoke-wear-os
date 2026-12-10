// How loud the game is: the web's three settings.
package com.itamapoke.wear.audio

/** The order is the stored setting; keep it. */
enum class SoundMode(val buzzes: Boolean, val sounds: Boolean) {
    Silent(false, false),
    Vibrate(true, false),
    Full(true, true);

    fun next() = values()[(ordinal + 1) % values().size]

    companion object {
        fun of(stored: Int) = values().getOrElse(stored) { Full }
    }
}
