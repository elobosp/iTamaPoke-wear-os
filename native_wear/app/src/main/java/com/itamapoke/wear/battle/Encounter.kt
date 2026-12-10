// The wild battle as the watch sees it: which step it is in, the buttons of
// that step, and what bezel, button and touch do with them. The battle itself
// is the core's.
package com.itamapoke.wear.battle

import com.itamapoke.wear.ui.FocusRing

enum class BattleStep { Prompt, Choose, Attack, Catch, Result }

enum class BattleButton(val left: Float, val top: Float, val width: Float, val height: Float) {
    // Later is on top: it is where a finger petting the creature already is.
    Later(93f, 226f, 280f, 48f),
    Fight(93f, 280f, 280f, 48f),
    Attack(58f, 348f, 108f, 58f),
    Dodge(179f, 348f, 108f, 58f),
    Rest(300f, 348f, 108f, 58f),
    Run(183f, 66f, 100f, 40f),
    Quick(74f, 292f, 150f, 50f),
    Heavy(242f, 292f, 150f, 50f),
    CloseAttacks(0f, 0f, 0f, 0f),  // anywhere else, or a double press
    Catch(94f, 372f, 136f, 52f),
    Leave(236f, 372f, 136f, 52f),
    Ok(118f, 372f, 230f, 52f);

    fun contains(x: Float, y: Float) = x >= left && x <= left + width && y >= top && y <= top + height
}

/** What the battle asks of the core. */
interface BattleCore {
    fun promptActive(): Boolean
    fun open(): Boolean
    fun resolved(): Boolean
    fun catchPending(): Boolean
    fun attackMenu(): Boolean
    fun perform(button: BattleButton)
}

/** A press this soon after a screen change was meant for the previous one. */
private const val SETTLE_MS = 500L
private const val AWAKE_MS = 30_000L

private fun buttonsOf(step: BattleStep) = when (step) {
    BattleStep.Prompt -> listOf(BattleButton.Later, BattleButton.Fight)
    BattleStep.Choose ->
        listOf(BattleButton.Attack, BattleButton.Dodge, BattleButton.Rest, BattleButton.Run)
    BattleStep.Attack -> listOf(BattleButton.Quick, BattleButton.Heavy)
    BattleStep.Catch -> listOf(BattleButton.Catch, BattleButton.Leave)
    BattleStep.Result -> listOf(BattleButton.Ok)
}

class Encounter(private val core: BattleCore, stepPx: Float) {
    /** Null when there is no prompt and no battle. */
    var step: BattleStep? = null
        private set
    private val ring = FocusRing(1, stepPx)
    private var changedAt = -SETTLE_MS
    private var inputAt = 0L
    private var outcome = false

    val buttons: List<BattleButton>
        get() = step?.let { buttonsOf(it) } ?: emptyList()

    val focused: BattleButton?
        get() = buttons.getOrNull(ring.index)

    /** Whether a press must wait to see if it is the first of two. */
    val nested: Boolean
        get() = step == BattleStep.Attack

    /** The fight itself, not just the invitation. */
    val fighting: Boolean
        get() = step != null && step != BattleStep.Prompt

    /** The step has only just changed: input was meant for the one before. */
    fun settling(nowMs: Long) = nowMs - changedAt < SETTLE_MS

    fun awake(nowMs: Long) = fighting && nowMs - inputAt < AWAKE_MS

    /** The battle or invitation has only just left the screen. */
    fun justClosed(nowMs: Long) = step == null && settling(nowMs)

    /** True once after the battle has changed the pet. */
    fun takeOutcome() = outcome.also { outcome = false }

    /** Follows the core; call once a frame and after acting. */
    fun sync(nowMs: Long) {
        val next = when {
            core.open() -> when {
                core.resolved() -> if (core.catchPending()) BattleStep.Catch else BattleStep.Result
                core.attackMenu() -> BattleStep.Attack
                else -> BattleStep.Choose
            }
            core.promptActive() -> BattleStep.Prompt
            else -> null
        }
        if (next == step) return
        if (next == BattleStep.Catch || next == BattleStep.Result || step == BattleStep.Catch) {
            outcome = true
        }
        step = next
        changedAt = nowMs
        if (next == null) return
        inputAt = nowMs
        ring.resize(buttonsOf(next).size)
        ring.reset()  // each step lists its harmless or usual answer first
    }

    fun rotate(delta: Float) {
        if (step != null) ring.onRotary(delta)
    }

    /** The button. False if the press is not the battle's to take. */
    fun press(nowMs: Long): Boolean {
        val button = focused ?: return settling(nowMs)
        if (!settling(nowMs)) act(button, nowMs)
        return true
    }

    /** False if there is no battle to touch. */
    fun tap(x: Float, y: Float, nowMs: Long): Boolean {
        val current = step ?: return false
        // These appear unasked, under a finger that may already be coming down.
        val unasked = current != BattleStep.Choose && current != BattleStep.Attack
        if (unasked && settling(nowMs)) return true
        val hit = buttons.firstOrNull { it.contains(x, y) }
        if (hit != null) {
            act(hit, nowMs)
        } else if (current == BattleStep.Attack) {
            act(BattleButton.CloseAttacks, nowMs)
        }
        return true
    }

    fun back() {
        if (step == BattleStep.Attack) core.perform(BattleButton.CloseAttacks)
    }

    private fun act(button: BattleButton, nowMs: Long) {
        inputAt = nowMs
        core.perform(button)
        sync(nowMs)
    }
}
