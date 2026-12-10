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
}

object Taps {
    /** [focused] and [focusedFood] are what the bezel is showing, if anything. */
    fun idle(
        x: Float,
        y: Float,
        isEgg: Boolean,
        sleeping: Boolean,
        feedOpen: Boolean,
        focused: Action? = null,
        focusedFood: Int? = null,
    ): Command {
        if (feedOpen) {
            val food = Layout.foodAt(x, y) ?: focusedFood ?: return Command.CloseMenu
            return if (food == 3) Command.FeedCandy else Command.FeedBerry(food)
        }
        if (isEgg) return Command.TapEgg
        (Layout.hitTest(x, y) ?: focused)?.let { action ->
            if (sleeping && action != Action.Light) return Command.None
            return when (action) {
                Action.Feed -> Command.OpenFeed
                Action.Play -> Command.None  // the minigames are milestone 3
                Action.Light -> Command.ToggleLight
                Action.Clean -> Command.Clean
            }
        }
        val onPet = x > 110f && x < 356f && y > 95f && y < 310f
        return if (onPet) Command.Caress else Command.None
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
