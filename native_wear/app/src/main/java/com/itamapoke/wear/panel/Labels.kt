// Screen texts the core has no fitting string for.
package com.itamapoke.wear.panel

// In tp_set_language's order: es, en, fr, de, it, pt, ko, Korean dex names.
private val CARD = listOf("FICHA", "CARD", "FICHE", "KARTE", "SCHEDA", "FICHA", "카드", "CARD")
private val PROFILE =
    listOf("PERFIL", "PROFILE", "PROFIL", "PROFIL", "PROFILO", "PERFIL", "프로필", "PROFILE")

private val SETTINGS = listOf(
    "AJUSTES", "SETTINGS", "REGLAGES", "OPTIONEN", "OPZIONI", "AJUSTES", "설정", "SETTINGS",
)
private val RENAME = listOf(
    "RENOMBRAR", "RENAME", "RENOMMER", "UMBENENNEN", "RINOMINA", "RENOMEAR", "이름 변경", "RENAME",
)

private val HELP = listOf(
    "AYUDA", "HELP", "AIDE", "HILFE", "AIUTO", "AJUDA", "도움말", "HELP",
)

fun helpLabel(language: Int) = HELP.getOrElse(language) { HELP[1] }

fun settingsLabel(language: Int) = SETTINGS.getOrElse(language) { SETTINGS[1] }

fun renameLabel(language: Int) = RENAME.getOrElse(language) { RENAME[1] }

fun cardLabel(language: Int) = CARD.getOrElse(language) { CARD[1] }

fun profileLabel(language: Int) = PROFILE.getOrElse(language) { PROFILE[1] }

// The core's words too long for a battle button, and what to say instead.
private val SHORT = mapOf(
    "ESQUIVAR" to "ESQUIVA", "AUSWEICHEN" to "DUCKEN", "DESCANSAR" to "CURA", "RIPOSA" to "CURA",
)
private const val LABEL_LETTERS = 15  // what a name-and-level slot holds

/** [label] with its first word shortened if it needs to be; the rest stays. */
fun shortBattleLabel(label: String): String {
    val word = label.substringBefore(' ')
    val short = SHORT[word] ?: return label
    return short + label.substring(word.length)
}

/** "NAME Lv.n", without the "Lv." when it would not fit. */
fun shortLevel(label: String) =
    if (label.length <= LABEL_LETTERS) label else label.replace(" Lv.", " ")

/** The Pokedex's way back, shortened where the core's does not fit. */
fun shortHint(hint: String) = if (hint == "touche pour revenir") "toucher: retour" else hint
