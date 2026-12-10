// The watch's one button does two things in a menu: a press confirms and a
// double press goes back. Telling them apart means holding the first press of
// a menu until the second can no longer follow.
package com.itamapoke.wear.ui

class ButtonClicks(private val windowMs: Long = 400) {
    private var pressedAt: Long? = null
    private var held: Command? = null

    /** What to do now; null while waiting. [nested] is true in anything the
     *  player can go back from; elsewhere every press acts at once. */
    fun press(nowMs: Long, nested: Boolean, confirm: Command): Command? {
        val second = pressedAt?.let { nowMs - it < windowMs } == true
        pressedAt = nowMs
        held = null
        if (!nested) return confirm
        if (second) {
            pressedAt = null
            return Command.CloseMenu
        }
        held = confirm
        return null
    }

    /** The held press, once its window has passed. */
    fun due(nowMs: Long): Command? {
        val since = pressedAt ?: return null
        if (nowMs - since < windowMs) return null
        return held.also { held = null }
    }

    /** The player moved on by touch or bezel. */
    fun cancel() {
        held = null
    }
}
