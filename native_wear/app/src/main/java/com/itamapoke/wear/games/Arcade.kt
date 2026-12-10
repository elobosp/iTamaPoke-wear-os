// The play menu and the game in progress: which screen, what the bezel points
// at and what the button does there. Ball, Catch and Clean are reaction games
// played by touch; Memo and Type are also played with bezel and button.
package com.itamapoke.wear.games

import com.itamapoke.wear.ui.FocusRing
import kotlin.random.Random

enum class GameKind(val left: Float, val top: Float, val width: Float, val height: Float) {
    Ball(92f, 140f, 138f, 76f),
    Catch(236f, 140f, 138f, 76f),
    Memo(92f, 224f, 138f, 76f),
    Clean(236f, 224f, 138f, 76f),
    Type(92f, 308f, 282f, 56f),
    Sack(0f, 0f, 0f, 0f);  // started from the card, not from the play menu

    fun contains(x: Float, y: Float) = x >= left && x <= left + width && y >= top && y <= top + height

    companion object {
        /** The tiles of the play menu. */
        val menu get() = values().filter { it != Sack }
    }
}

/** A game nobody touches stops holding the screen on after this. */
private const val AWAKE_MS = 30_000L

/** Input this soon after a result appears or goes was still meant for the game. */
private const val SETTLE_MS = 700L

/** Pads in the order a clockwise bezel visits them. */
private val CLOCKWISE = intArrayOf(0, 1, 3, 2)

class Arcade(
    private val random: Random,
    private val effectPct: (Int, Int) -> Int,
    private val report: (GameKind, Int) -> Outcome,
    stepPx: Float,
) {
    var open = false
        private set
    var game: MiniGame? = null
        private set
    var kind = GameKind.Ball
        private set

    private val menu = FocusRing(GameKind.menu.size, stepPx)
    private val pads = FocusRing(CLOCKWISE.size, stepPx)
    private val rows = FocusRing(3, stepPx)

    private var inputAt = 0L
    private var turned = false  // the bezel reports no time: tick stamps it
    private var quietUntil = 0L
    private var resultSeen = false
    private var dozedAt: Long? = null
    private var dozed = 0L

    /** The games' own time: it stands still while the screen is dimmed, so
     *  every deadline waits. All the times above are on this clock. */
    fun clock(nowMs: Long) = (dozedAt ?: nowMs) - dozed

    fun doze(nowMs: Long) {
        if (dozedAt == null) dozedAt = nowMs
    }

    fun wake(nowMs: Long) {
        dozedAt?.let { dozed += nowMs - it }
        dozedAt = null
    }

    /** A game someone is still playing, or a result still being read. */
    fun awake(nowMs: Long) = game?.let { it.over || clock(nowMs) - inputAt < AWAKE_MS } == true

    val menuFocus: Int get() = menu.index
    val focusedPad: Int get() = CLOCKWISE[pads.index]
    val focusedRow: Int get() = rows.index

    /** Whether a press here must wait to see if it is the first of two. */
    val nested: Boolean
        get() = game.let { it == null || it.over || (it !is MemoGame && it !is TypeGame) }

    /** True for input aimed at a game that has just ended; it goes on being
     *  true until the hand pauses. */
    fun swallow(realMs: Long) = quiet(clock(realMs))

    private fun quiet(nowMs: Long): Boolean {
        noticeResult(nowMs)
        if (nowMs >= quietUntil) return false
        quietUntil = nowMs + SETTLE_MS
        return true
    }

    fun openMenu() {
        open = true
        game = null
        quietUntil = 0
        menu.reset()
    }

    fun startSack(nowMs: Long) {
        open = true
        inputAt = clock(nowMs)
        start(GameKind.Sack, clock(nowMs))
    }

    fun close() {
        open = false
        game = null
    }

    /** One level up: from a game to the menu (nothing recorded), then out.
     *  The sack did not come from the menu, so it leaves at once. */
    fun back() {
        if (game != null && kind != GameKind.Sack) game = null else close()
    }

    fun rotate(delta: Float) {
        turned = true
        when (game) {
            null -> menu.onRotary(delta)
            is MemoGame -> pads.onRotary(delta)
            is TypeGame -> rows.onRotary(delta)
            else -> Unit
        }
    }

    /** The button; the effect to sound, if any. */
    fun press(realMs: Long): Int? {
        if (!open) return null
        val nowMs = clock(realMs)
        inputAt = nowMs
        if (quiet(nowMs)) return null
        val current = game
        if (current == null) {
            start(GameKind.menu[menu.index], nowMs)
            return null
        }
        if (current.over) {
            dismiss(nowMs)
            return null
        }
        return when (current) {
            is MemoGame -> current.answer(focusedPad, nowMs)
            is TypeGame -> current.answer(focusedRow, nowMs)
            else -> null
        }
    }

    fun tap(x: Float, y: Float, realMs: Long): Int? {
        if (!open) return null
        val nowMs = clock(realMs)
        inputAt = nowMs
        if (quiet(nowMs)) return null
        val current = game
        if (current == null) {
            val picked = GameKind.menu.firstOrNull { it.contains(x, y) }
            if (picked == null) close() else start(picked, nowMs)
            return null
        }
        if (current.over) {
            dismiss(nowMs)
            return null
        }
        return current.tap(x, y, nowMs)
    }

    fun tick(realMs: Long, dtMs: Long): Int? {
        val current = game ?: return null
        val nowMs = clock(realMs)
        if (turned) {
            inputAt = nowMs
            turned = false
        }
        val sound = current.step(nowMs, dtMs)
        noticeResult(nowMs)
        if (current.done(nowMs)) dismiss(nowMs)
        return sound
    }

    private fun noticeResult(nowMs: Long) {
        if (game?.over == true && !resultSeen) {
            resultSeen = true
            quietUntil = nowMs + SETTLE_MS
        }
    }

    /** The result card goes, and what is under it is not to be touched yet. */
    private fun dismiss(nowMs: Long) {
        close()
        quietUntil = nowMs + SETTLE_MS
    }

    private fun start(picked: GameKind, nowMs: Long) {
        resultSeen = false
        quietUntil = 0
        kind = picked
        pads.reset()
        rows.reset()
        val result = { score: Int -> report(picked, score) }
        game = when (picked) {
            GameKind.Ball -> BallGame(random, result).also { it.start(nowMs) }
            GameKind.Catch -> CatchGame(random, result).also { it.start(nowMs) }
            GameKind.Memo -> MemoGame(random, result).also { it.start(nowMs) }
            GameKind.Clean -> CleanGame(random, result).also { it.start(nowMs) }
            GameKind.Type -> TypeGame(random, effectPct, result).also { it.start(nowMs) }
            GameKind.Sack -> SackGame(result).also { it.start(nowMs) }
        }
    }
}
