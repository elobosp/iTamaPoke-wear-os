// Screen texts the core has no fitting string for.
package com.itamapoke.wear.panel

import com.itamapoke.wear.audio.SoundMode
import com.itamapoke.wear.download.Download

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

// The core's "SON TODO" does not say it is the sound, and reads as if single
// sounds could be picked.
private val SOUND = listOf("SONIDO", "SOUND", "SON", "TON", "AUDIO", "SOM", "소리", "SOUND")

// In SoundMode's order: nothing, vibration only, everything.
private val SOUND_VALUES = listOf(
    listOf("APAGADO", "SOLO VIBRACIÓN", "ACTIVADO"),
    listOf("OFF", "VIBRATE ONLY", "ON"),
    listOf("COUPÉ", "VIBREUR SEUL", "ACTIVÉ"),
    listOf("AUS", "NUR VIBRATION", "AN"),
    listOf("SPENTO", "SOLO VIBRAZIONE", "ATTIVO"),
    listOf("DESLIGADO", "SÓ VIBRAÇÃO", "LIGADO"),
    listOf("꺼짐", "진동만", "켜짐"),
)

fun soundTitle(language: Int) = SOUND.getOrElse(language) { SOUND[1] }

fun soundValue(mode: SoundMode, language: Int) =
    SOUND_VALUES.getOrElse(language) { SOUND_VALUES[1] }[mode.ordinal]

private val NOTICES = listOf(
    "AVISOS", "NOTICES", "ALERTES", "MELDUNGEN", "AVVISI", "AVISOS", "알림", "NOTICES",
)
private val YES = listOf("SÍ", "YES", "OUI", "JA", "SÌ", "SIM", "켜짐", "YES")
private val NO = listOf("NO", "NO", "NON", "NEIN", "NO", "NÃO", "꺼짐", "NO")

fun noticesTitle(language: Int) = NOTICES.getOrElse(language) { NOTICES[1] }

fun yesNo(yes: Boolean, language: Int) =
    (if (yes) YES else NO).let { it.getOrElse(language) { _ -> it[1] } }

private val CONTENT = listOf(
    "CONTENIDO", "CONTENT", "CONTENU", "INHALTE", "CONTENUTI", "CONTEÚDO", "콘텐츠", "CONTENT",
)

// In Download's order: not asked, waiting, running, done, failed.
private val DOWNLOAD = listOf(
    listOf("DESCARGAR", "ESPERA CARGADOR Y WI-FI", "BAJANDO", "COMPLETO", "FALLÓ: REINTENTAR"),
    listOf("DOWNLOAD", "NEEDS CHARGER AND WI-FI", "LOADING", "COMPLETE", "FAILED: RETRY"),
    listOf("TÉLÉCHARGER", "ATTEND CHARGEUR ET WI-FI", "EN COURS", "COMPLET", "ÉCHEC : RÉESSAYER"),
    listOf("LADEN", "WARTET AUF STROM UND WLAN", "LÄDT", "FERTIG", "FEHLER: NOCHMAL"),
    listOf("SCARICA", "ATTENDE RICARICA E WI-FI", "SCARICO", "COMPLETO", "ERRORE: RIPROVA"),
    listOf("BAIXAR", "AGUARDA CARGA E WI-FI", "BAIXANDO", "COMPLETO", "FALHOU: REPETIR"),
    listOf("다운로드", "충전기와 와이파이 대기", "받는 중", "완료", "실패: 다시 시도"),
)

fun contentTitle(language: Int) = CONTENT.getOrElse(language) { CONTENT[1] }

fun downloadValue(state: Download, percent: Int, language: Int): String {
    val word = DOWNLOAD.getOrElse(language) { DOWNLOAD[1] }[state.ordinal]
    return if (state == Download.Running) "$word $percent%" else word
}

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
