// The five minigames, a port of web/minigames.js: physics, timers and score
// only. Drawing is GameRenderer's; what a result is worth is the core's, and
// reaches the games through [report].
package com.itamapoke.wear.games

import kotlin.math.sqrt
import kotlin.random.Random

/** Effect ids (audio.js's table). */
object Sfx {
    const val bounce = 2
    const val catchOk = 12
    const val catchFail = 13
    const val memoPad = 23  // plus the pad number
    const val effective = 30
    const val weak = 31
    const val ok = 32
    const val bad = 33
}

/** What the core made of a finished game: a new record, and the stat gained. */
class Outcome(val newHigh: Boolean, val gain: Int = 0)

private const val RESULT_MS = 4_000L
private const val LIVES = 3
private const val CX = 233f
private const val CY = 233f

abstract class MiniGame(private val report: (score: Int) -> Outcome) {
    var score = 0
        protected set
    var misses = 0
        protected set

    /** Null while playing. */
    var outcome: Outcome? = null
        private set
    private var overUntil = 0L

    val over: Boolean
        get() = outcome != null

    /** The result card has been up long enough. */
    fun done(nowMs: Long) = over && nowMs >= overUntil

    /** Advances time; the effect to sound, if any. */
    abstract fun step(nowMs: Long, dtMs: Long): Int?

    abstract fun tap(x: Float, y: Float, nowMs: Long): Int?

    protected fun finish(nowMs: Long) {
        if (over) return
        outcome = report(score)
        overUntil = nowMs + RESULT_MS
    }

    /** True if that was the last life. */
    protected fun miss(nowMs: Long): Boolean {
        misses += 1
        if (misses < LIVES) return false
        finish(nowMs)
        return true
    }

    protected fun near(x: Float, y: Float, cx: Float, cy: Float, r: Float) =
        (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r
}

class BallGame(private val random: Random, report: (Int) -> Outcome) : MiniGame(report) {
    var ballX = CX
        private set
    var ballY = 96f
        private set
    var vx = 0f
        private set
    var vy = 0f
        private set
    var petX = CX
        private set
    var hitX = 0f
        private set
    var hitY = 0f
        private set
    var hitAt = 0L
        private set

    fun start(nowMs: Long) = respawn()

    private fun respawn() {
        ballX = 150 + random.nextFloat() * 166
        ballY = 96f
        val speed = minOf(1.6f + score * 0.05f, 4f)
        vx = if (random.nextBoolean()) speed else -speed
        vy = 0f
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (over) return null
        // Scaled against the original's 85 ms frame.
        val k = minOf(dtMs, 100L) / 85f
        vy += minOf(0.40f + score * 0.013f, 0.80f) * k
        ballX += vx * k
        ballY += vy * k

        val dx = ballX - CX
        val dy = ballY - CY
        val d = sqrt(dx * dx + dy * dy)
        if (d > 205f) {
            val nx = dx / d
            val ny = dy / d
            val dot = vx * nx + vy * ny
            if (dot > 0) {
                vx = (vx - 2 * dot * nx) * 0.85f
                vy = (vy - 2 * dot * ny) * 0.85f
            }
            ballX = CX + nx * 205
            ballY = CY + ny * 205
        }
        if (ballY > 384f && !miss(nowMs)) respawn()
        petX += ((ballX - petX) * 0.12f * k).coerceIn(-7f, 7f)
        return null
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        if (over) return null
        val dx = ballX - x
        val dy = ballY - y
        if (dx * dx + dy * dy >= 74f * 74f) return null
        score += 1
        vy = -(6.6f + if (score > 16) 3.5f else score * 0.22f)
        vx = (vx + dx * 0.12f).coerceIn(-6.5f, 6.5f)
        hitX = ballX
        hitY = ballY
        hitAt = nowMs
        return Sfx.bounce
    }
}

const val CATCH_MS = 20_000L

class CatchGame(private val random: Random, report: (Int) -> Outcome) : MiniGame(report) {
    var targetX = CX
        private set
    var targetY = 220f
        private set

    /** 0 food, 1 blue berry, 2 green berry. */
    var icon = 0
        private set
    var targetUntil = 0L
        private set
    var runUntil = 0L
        private set
    var hitX = 0f
        private set
    var hitY = 0f
        private set
    var hitAt = 0L
        private set

    fun start(nowMs: Long) {
        runUntil = nowMs + CATCH_MS
        respawn(nowMs)
    }

    private fun respawn(nowMs: Long) {
        targetX = 86f + random.nextInt(294)
        targetY = 118f + random.nextInt(206)
        icon = random.nextInt(3)
        targetUntil = nowMs + (980 - minOf(score * 35, 530))
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (over) return null
        if (nowMs >= runUntil) {
            finish(nowMs)
        } else if (nowMs >= targetUntil && !miss(nowMs)) {
            respawn(nowMs)
        }
        return null
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        if (over) return null
        if (near(x, y, targetX, targetY, 52f)) {
            score += 1
            hitX = targetX
            hitY = targetY
            hitAt = nowMs
            respawn(nowMs)
            return Sfx.catchOk
        }
        if (!miss(nowMs)) respawn(nowMs)
        return Sfx.catchFail
    }
}

private const val MEMO_MAX = 14
private const val MEMO_PAUSE_MS = 900L

class MemoGame(private val random: Random, report: (Int) -> Outcome) : MiniGame(report) {
    val sequence = mutableListOf<Int>()
    var showing = false
        private set

    /** How many pads of this round have been answered. */
    var answered = 0
        private set

    /** The pad lit by the playback, or -1. */
    var activePad = -1
        private set

    /** After a wrong answer, the pad that was right, or -1. */
    var hintPad = -1
        private set
    var flashPad = -1
        private set
    var flashGood = false
        private set
    var flashUntil = 0L
        private set
    private var shown = 0
    private var nextAt = 0L
    private var failUntil = 0L
    private var turnUntil = 0L

    val failing: Boolean
        get() = failUntil != 0L

    fun start(nowMs: Long) = startRound(nowMs, 350)

    private fun startRound(nowMs: Long, delay: Long) {
        if (sequence.size < MEMO_MAX) sequence += random.nextInt(4)
        shown = 0
        answered = 0
        activePad = -1
        hintPad = -1
        showing = true
        nextAt = nowMs + delay
        turnUntil = 0
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (over) return null
        if (failing) {
            if (nowMs >= failUntil) finish(nowMs)
            return null
        }
        if (!showing || nowMs < nextAt) return null
        if (activePad >= 0) {
            activePad = -1
            shown += 1
            if (shown >= sequence.size) {
                showing = false
                answered = 0
                turnUntil = nowMs + 520
            } else {
                nextAt = nowMs + 150
            }
            return null
        }
        activePad = sequence[shown]
        nextAt = nowMs + 480
        return Sfx.memoPad + activePad
    }

    /** False while the sequence plays: nothing is accepted then. */
    fun listening(nowMs: Long) = !over && !showing && !failing && nowMs >= turnUntil

    fun answer(pad: Int, nowMs: Long): Int? {
        if (!listening(nowMs)) return null
        flashPad = pad
        flashGood = pad == sequence[answered]
        if (!flashGood) {
            flashUntil = nowMs + 620
            hintPad = sequence[answered]
            failUntil = flashUntil
            return Sfx.memoPad + pad
        }
        answered += 1
        flashUntil = nowMs + 180
        if (answered >= sequence.size) {
            score += 1
            if (sequence.size >= MEMO_MAX) {
                finish(nowMs)
            } else {
                flashUntil = nowMs + MEMO_PAUSE_MS
                startRound(nowMs, MEMO_PAUSE_MS)
            }
        }
        return Sfx.memoPad + pad
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        val pad = (0 until 4).firstOrNull { near(x, y, padX[it], padY[it], 54f) } ?: return null
        return answer(pad, nowMs)
    }

    companion object {
        val padX = floatArrayOf(142f, 324f, 142f, 324f)
        val padY = floatArrayOf(164f, 164f, 318f, 318f)
    }
}

const val CLEAN_MS = 18_000L

class CleanGame(private val random: Random, report: (Int) -> Outcome) : MiniGame(report) {
    /** Dirt on the habitat: four places, empty ones null. */
    val spots = arrayOfNulls<Pair<Float, Float>>(4)
    var until = 0L
        private set
    var hitX = 0f
        private set
    var hitY = 0f
        private set
    var hitAt = 0L
        private set
    private var spawnAt = 0L

    fun start(nowMs: Long) {
        until = nowMs + CLEAN_MS
        spawnAt = nowMs
        spawn()
    }

    private fun spawn() {
        val free = spots.indexOfFirst { it == null }
        if (free >= 0) spots[free] = (88f + random.nextInt(290)) to (122f + random.nextInt(224))
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (over) return null
        if (nowMs >= until) {
            finish(nowMs)
        } else if (nowMs >= spawnAt) {
            spawn()
            spawnAt = nowMs + 720 - if (score > 12) 260 else score * 20
        }
        return null
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        if (over) return null
        for (i in spots.indices) {
            val (sx, sy) = spots[i] ?: continue
            if (!near(x, y, sx, sy, 38f)) continue
            spots[i] = null
            score += 1
            hitX = sx
            hitY = sy
            hitAt = nowMs
            return Sfx.ok
        }
        miss(nowMs)
        return Sfx.bad
    }
}

const val QUESTION_MS = 4_200L

/** [effectPct] is the core's type chart: attacker against defender. */
class TypeGame(
    private val random: Random,
    private val effectPct: (Int, Int) -> Int,
    report: (Int) -> Outcome,
) : MiniGame(report) {
    var enemy = 0
        private set
    var choices = listOf<Int>()
        private set
    var correct = 0
        private set
    var until = 0L
        private set

    fun start(nowMs: Long) = next(nowMs)

    private fun next(nowMs: Long) {
        val q = random.nextInt(DEFENDERS.size)
        enemy = DEFENDERS[q]
        val answer = COUNTERS[q]
        correct = random.nextInt(3)
        val picked = IntArray(3)
        picked[correct] = answer
        for (i in 0 until 3) {
            if (i == correct) continue
            var candidate: Int
            do {
                candidate = 1 + random.nextInt(TYPES)
            } while (candidate == answer || candidate in picked || effectPct(candidate, enemy) > 100)
            picked[i] = candidate
        }
        choices = picked.toList()
        until = nowMs + QUESTION_MS
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (!over && nowMs >= until && !miss(nowMs)) next(nowMs)
        return null
    }

    fun answer(choice: Int, nowMs: Long): Int? {
        if (over) return null
        if (choice == correct) {
            score += 1
            next(nowMs)
            return Sfx.effective
        }
        miss(nowMs)
        return Sfx.weak
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        if (x < 88f || x > 378f) return null
        val row = (0 until 3).firstOrNull { y >= rowTop(it) && y <= rowTop(it) + 52 } ?: return null
        return answer(row, nowMs)
    }

    companion object {
        private const val TYPES = 18
        private val DEFENDERS = intArrayOf(5, 2, 3, 4, 13, 9, 10, 8, 11, 14, 15, 6, 16, 17, 18)
        private val COUNTERS = intArrayOf(2, 3, 5, 9, 3, 3, 4, 11, 12, 14, 6, 2, 7, 2, 17)

        /** Answer rows, a little taller than the web's for a fingertip. */
        fun rowTop(row: Int): Float = 206f + row * 60
    }
}

private const val SACK_MS = 10_000L

/** The training sack: as many hits as fit in ten seconds. */
class SackGame(report: (Int) -> Outcome) : MiniGame(report) {
    private var until = 0L
    var msLeft = SACK_MS
        private set
    var hitAt = 0L
        private set

    fun start(nowMs: Long) {
        until = nowMs + SACK_MS
    }

    override fun step(nowMs: Long, dtMs: Long): Int? {
        if (over) return null
        msLeft = maxOf(0L, until - nowMs)
        if (msLeft == 0L) finish(nowMs)
        return null
    }

    override fun tap(x: Float, y: Float, nowMs: Long): Int? {
        if (over || nowMs >= until) return null
        score += 1
        hitAt = nowMs
        return Sfx.bounce
    }
}
