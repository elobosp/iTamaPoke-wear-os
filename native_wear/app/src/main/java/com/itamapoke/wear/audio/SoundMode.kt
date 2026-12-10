// How loud the game is: the web's three settings.
package com.itamapoke.wear.audio

/** In the order of the core's labels (tp_sound_mode_label). */
enum class SoundMode(val buzzes: Boolean, val sounds: Boolean) {
    Silent(false, false),
    Vibrate(true, false),
    Full(true, true);

    fun next() = values()[(ordinal + 1) % values().size]

    companion object {
        fun of(stored: Int) = values().getOrElse(stored) { Full }
    }
}
