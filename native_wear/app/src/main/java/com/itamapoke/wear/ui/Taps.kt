// What a tap means, kept apart from drawing so it can be tested.
package com.itamapoke.wear.ui

sealed interface Command {
    object None : Command
    object NextLanguage : Command
    data class ChooseStarter(val slot: Int) : Command
    object TapEgg : Command
    object OpenFeed : Command
    object CloseMenu : Command
    data class FeedBerry(val color: Int) : Command
    object FeedCandy : Command
    object ToggleLight : Command
    object Clean : Command
    object Caress : Command
    data class Ask(val dialog: Dialog) : Command
    object OpenGames : Command
    object OpenDex : Command
    object OpenMenu : Command
    object OpenCard : Command
    object OpenSettings : Command
    object OpenExpedition : Command

    /** The button in a list screen. */
    object PressPanel : Command

    /** The button inside the Pokedex. */
    object PressDex : Command

    /** The button on the play menu. */
    object PressGame : Command

    /** The button in the battle's attack menu. */
    object PressBattle : Command
    /** The button on a tutorial page. */
    object NextTip : Command
    object Accept : Command
    object Decline : Command
}

object Taps {
    fun idle(
        x: Float,
        y: Float,
        isEgg: Boolean,
        sleeping: Boolean,
        feedOpen: Boolean,
        cta: Cta? = null,
        expedition: Boolean = false,
    ): Command {
        if (feedOpen) {
            val food = Layout.foodAt(x, y) ?: return Command.CloseMenu
            return food(food)
        }
        if (isEgg) return Command.TapEgg
        if (cta != null && Layout.onCta(cta, x, y)) return of(cta)
        if (Layout.onName(x, y)) return Command.OpenMenu
        if (expedition && Layout.onExpedition(x, y)) return Command.OpenExpedition
        Layout.hitTest(x, y)?.let { action ->
            return if (sleeping && action != Action.Light) Command.None else of(action)
        }
        val onPet = x > 110f && x < 356f && y > 95f && y < 310f
        return if (onPet) Command.Caress else Command.None
    }

    /** The watch's lower button: the click the bezel does not have. Asleep,
     *  waking is the only thing there is to do. */
    fun confirm(
        isEgg: Boolean,
        sleeping: Boolean,
        feedOpen: Boolean,
        focused: Action?,
        focusedFood: Int,
        cta: Cta? = null,
        menuFocused: Boolean = false,
    ): Command = when {
        feedOpen -> food(focusedFood)
        isEgg -> Command.TapEgg
        sleeping -> Command.ToggleLight
        menuFocused -> Command.OpenMenu
        // No action focused: the ring is on the big button.
        focused == null -> cta?.let { of(it) } ?: Command.None
        else -> of(focused)
    }

    /** A tap while [dialog] is open. Only the release question closes by
     *  tapping elsewhere, as in the web build. */
    fun dialog(x: Float, y: Float, dialog: Dialog): Command = when {
        Layout.onAnswer(dialog.acceptRow, x, y) -> Command.Accept
        Layout.onAnswer(dialog.safeRow, x, y) -> Command.Decline
        dialog == Dialog.Release -> Command.CloseMenu
        else -> Command.None
    }

    /** The button on the focused answer: [focused] is its row. */
    fun confirmDialog(focused: Int, dialog: Dialog): Command =
        if (focused == dialog.acceptRow) Command.Accept else Command.Decline

    private fun of(cta: Cta) = when (cta) {
        Cta.Evolve -> Command.Ask(Dialog.Evolve)
        Cta.Farewell -> Command.Ask(Dialog.Farewell)
        Cta.Runaway -> Command.Ask(Dialog.Runaway)
    }

    private fun food(column: Int) =
        if (column == 3) Command.FeedCandy else Command.FeedBerry(column)

    private fun of(action: Action) = when (action) {
        Action.Feed -> Command.OpenFeed
        Action.Play -> Command.OpenGames
        Action.Light -> Command.ToggleLight
        Action.Clean -> Command.Clean
    }

    fun starter(x: Float, y: Float, page: Int, count: Int): Command {
        if (x >= TP.pillLeft && x <= TP.pillLeft + TP.pillWidth &&
            y >= TP.pillTop && y <= TP.pillTop + TP.pillHeight
        ) {
            return Command.NextLanguage
        }
        val row = Layout.starterRowAt(x, y) ?: return Command.None
        val slot = page * TP.rows + row
        return if (slot < count) Command.ChooseStarter(slot) else Command.None
    }

    /** Starter picker page after moving [delta] pages from [page]. */
    fun page(page: Int, delta: Int, count: Int): Int {
        val pages = maxOf(1, (count + TP.rows - 1) / TP.rows)
        return (page + delta).coerceIn(0, pages - 1)
    }
}
