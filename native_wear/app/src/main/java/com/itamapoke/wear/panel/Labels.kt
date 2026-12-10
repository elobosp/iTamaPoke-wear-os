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

fun settingsLabel(language: Int) = SETTINGS.getOrElse(language) { SETTINGS[1] }

fun renameLabel(language: Int) = RENAME.getOrElse(language) { RENAME[1] }

fun cardLabel(language: Int) = CARD.getOrElse(language) { CARD[1] }

fun profileLabel(language: Int) = PROFILE.getOrElse(language) { PROFILE[1] }
