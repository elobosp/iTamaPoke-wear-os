// What the creature does on the idle screen when no mood overrides it, and
// where it stands: a port of web/behaviour.js (itself of upstream's
// behNext/drawPetPMD).
package com.itamapoke.wear.ui

import com.itamapoke.wear.assets.Tpk2Sprite

/** Animation ids of a TPK2 sheet. */
object Act {
    const val idle = 0
    const val walkL = 1
    const val walkR = 2
    const val sleep = 3
    const val eat = 4
    const val hurt = 5
    const val pose = 7
    const val nod = 9
    const val breath = 10
}

/** PetMood in pet.h. */
object Mood {
    const val happy = 0
    const val sad = 1
    const val eating = 2
    const val sleeping = 3
}

data class Pose(
    val act: Int = Act.idle,
    val x: Float = TP.cx,
    val elapsedMs: Long = 0,
    val loop: Boolean = true,
    val yOffset: Float = 0f,
)

private const val STAND = 0
private const val STROLL = 1
private const val GESTURE = 2
private const val SPEED = 0.03f  // units per millisecond

fun Tpk2Sprite.has(act: Int) = actions[act] != null

/** [random] returns 0 until the bound it is given. */
class Behaviour(private val random: (Int) -> Int) {
    private var mode = STAND
    private var gesture = Act.idle
    private var startedMs = 0L
    private var untilMs = 0L
    private var x = TP.cx
    private var targetX = TP.cx
    private var lastMs: Long? = null

    var pose = Pose()
        private set

    fun advance(nowMs: Long, sprite: Tpk2Sprite?, mood: Int): Pose {
        if (sprite == null) return Pose().also { pose = it }
        val dt = nowMs - (lastMs ?: nowMs)
        lastMs = nowMs

        var act = Act.idle
        var loop = true
        var yOffset = 0f
        if (mood == Mood.sleeping && sprite.has(Act.sleep)) {
            act = Act.sleep
            mode = STAND
        } else if (mood == Mood.eating && sprite.has(Act.eat)) {
            act = Act.eat
            startedMs = 0  // the eating cycle free-runs
        } else if (mood == Mood.eating) {
            // Only some sheets animate eating: stand still and chew.
            mode = STAND
            yOffset = if (nowMs / 170 % 2 == 0L) -3f else 0f
        } else if (mood == Mood.sad && sprite.has(Act.hurt)) {
            act = Act.hurt
        } else {
            if (nowMs > untilMs) next(nowMs, sprite)
            if (mode == STROLL) {
                val distance = targetX - x
                if (kotlin.math.abs(distance) < 4f) {
                    next(nowMs, sprite)
                } else {
                    // Capped so a stall does not teleport it.
                    val step = minOf(dt, 100L) * SPEED
                    x += if (distance > 0) step else -step
                    act = if (distance > 0) Act.walkR else Act.walkL
                }
            } else {
                act = if (mode == GESTURE) gesture else Act.idle
                loop = false
            }
            if (!sprite.has(act)) act = Act.idle
        }
        pose = Pose(act, x, nowMs - startedMs, loop || act == Act.idle, yOffset)
        return pose
    }

    /** The pose it strikes when the bath is over. */
    fun celebrate(nowMs: Long, sprite: Tpk2Sprite?) {
        if (sprite == null || !sprite.has(Act.pose)) return
        play(nowMs, sprite, Act.pose, times = 2)
    }

    private fun next(nowMs: Long, sprite: Tpk2Sprite) {
        startedMs = nowMs
        val roll = random(100)
        if (roll < 35 && (sprite.has(Act.walkL) || sprite.has(Act.walkR))) {
            mode = STROLL
            targetX = 150f + random(176)
            untilMs = nowMs + 15_000
            return
        }
        if (roll < 60) {
            // Hop and sit are left out: one leaves the frame, the other turns its back.
            val flair = listOf(Act.pose, Act.nod, Act.breath).filter { sprite.has(it) }
            if (flair.isNotEmpty()) {
                play(nowMs, sprite, flair[random(flair.size)])
                return
            }
        }
        mode = STAND
        untilMs = nowMs + 2_000 + random(3_000)
    }

    private fun play(nowMs: Long, sprite: Tpk2Sprite, act: Int, times: Int = 1) {
        mode = GESTURE
        gesture = act
        startedMs = nowMs
        val total = sprite.actions[act]!!.ms.sum().let { if (it == 0) 100 else it }
        untilMs = nowMs + total.toLong() * times
    }
}
