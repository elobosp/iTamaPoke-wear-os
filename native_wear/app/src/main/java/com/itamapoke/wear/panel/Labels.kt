// The two screen names the core has no string for.
package com.itamapoke.wear.panel

// In tp_set_language's order: es, en, fr, de, it, pt, ko, Korean dex names.
private val CARD = listOf("FICHA", "CARD", "FICHE", "KARTE", "SCHEDA", "FICHA", "카드", "CARD")
private val PROFILE =
    listOf("PERFIL", "PROFILE", "PROFIL", "PROFIL", "PROFILO", "PERFIL", "프로필", "PROFILE")

fun cardLabel(language: Int) = CARD.getOrElse(language) { CARD[1] }

fun profileLabel(language: Int) = PROFILE.getOrElse(language) { PROFILE[1] }
