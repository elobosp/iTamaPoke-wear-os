package com.itamapoke.wear.ui

/** Sizes in the 466-unit logical square the whole app is drawn in. */
object Layout {
    /** Nothing smaller is readable on the watch. */
    const val minTextUnits = 22f

    fun textSize(role: TextRole): Float = when (role) {
        TextRole.Title -> 34f
        TextRole.Status -> 28f
        TextRole.Label, TextRole.Value, TextRole.ButtonLabel -> 24f
        TextRole.Hint, TextRole.TypeChip -> 22f
    }
}
