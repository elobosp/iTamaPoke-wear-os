// When to tell the player, with the app closed, and what to say.
package com.itamapoke.wear.notify

private const val SOONEST = 15
private const val QUIET_FROM = 22 * 60
private const val QUIET_UNTIL = 8 * 60
private const val DAY = 24 * 60

/** Minutes from now until the notice should show, or null for none.
 *  [minutes] is the core's tp_minutes_until_need; [minuteOfDay] is local. */
fun noticeDelay(minutes: Int, egg: Boolean, minuteOfDay: Int): Int? {
    if (minutes < 0) return null
    val delay = if (egg) minutes else maxOf(minutes, SOONEST)
    return delay + quietDelay((minuteOfDay + delay) % DAY)
}

/** Minutes until the quiet hours end; 0 outside them. */
fun quietDelay(minuteOfDay: Int): Int = when {
    minuteOfDay >= QUIET_FROM -> DAY - minuteOfDay + QUIET_UNTIL
    minuteOfDay < QUIET_UNTIL -> QUIET_UNTIL - minuteOfDay
    else -> 0
}

// In tp_set_language's order: es, en, fr, de, it, pt, ko, Korean dex names.
private val CARE = listOf(
    "Tu mascota te necesita", "Your pet needs you", "Ton compagnon a besoin de toi",
    "Dein Haustier braucht dich", "Il tuo cucciolo ha bisogno di te",
    "Seu bichinho precisa de você", "펫이 당신을 기다려요",
)
private val HATCHED = listOf(
    "¡El huevo ha nacido!", "The egg has hatched!", "L'œuf a éclos !",
    "Das Ei ist geschlüpft!", "L'uovo si è schiuso!", "O ovo chocou!", "알이 부화했어요!",
)

fun noticeText(language: Int, egg: Boolean): String {
    val texts = if (egg) HATCHED else CARE
    return texts.getOrElse(language) { texts[1] }
}
