// What each list screen says and does, read from the core every time it is
// shown. A port of web/card.js, web/expedition.js and the web's settings.
package com.itamapoke.wear.panel

import com.itamapoke.wear.audio.SoundMode
import com.itamapoke.wear.download.DownloadState
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.ui.LANGUAGE_CODES
import com.itamapoke.wear.ui.Tone

/** One line of a list screen. With [act] it is a button. */
class Row(
    val title: String,
    val detail: String = "",
    val tone: Tone? = null,
    /** A bar under the text, 0 to 1. */
    val bar: Float? = null,
    val act: (() -> Unit)? = null,
)

class PanelContent(
    val title: String,
    val rows: List<Row>,
    val state: Int = 0,
    /** A row that does nothing, for when [state] changes. */
    val rest: Int = 0,
)

/** What a button can ask of the screen around the list. */
interface PanelActions {
    fun push(screen: Screen)
    fun back()

    /** A core call that changed the pet: sound [effect] and save. */
    fun changed(effect: Int)
    fun deny()
    fun openDex()
    fun fight()
    fun train()
    fun rename()
    fun soundMode(): SoundMode
    fun cycleSound()
    fun cycleLanguage()

    /** Notices with the app closed. */
    fun noticesOn(): Boolean
    fun toggleNotices()

    /** Sprites, cries and texts fetched onto the watch. */
    fun download(): DownloadState
    fun toggleDownload()

    /** Shows the gesture tutorial again. */
    fun help()
}

private const val SFX_TAP = 0
private const val SFX_MEDAL = 6

private fun ratio(value: Int, max: Int) =
    if (max > 0) (value.toFloat() / max).coerceIn(0f, 1f) else 0f

fun panelContent(screen: Screen, ui: PanelActions): PanelContent = when (screen) {
    Screen.Menu -> menu(ui)
    Screen.Card -> card(ui)
    Screen.Profile -> profile(ui)
    Screen.Personality -> personality()
    Screen.Daily -> daily()
    Screen.Box -> box(ui)
    Screen.Battle -> battle(ui)
    Screen.Medals -> medals()
    Screen.Progress -> progress()
    Screen.Expedition -> expedition(ui)
    Screen.TrainChoice -> trainChoice(ui)
    Screen.Settings -> settings(ui)
}

private fun menu(ui: PanelActions) = PanelContent(
    Core.tp_name(),
    listOf(
        Row(cardLabel(Core.tp_language()), tone = Tone.Blue) { ui.push(Screen.Card) },
        Row("POKEDEX", tone = Tone.Danger) { ui.openDex() },
        Row(settingsLabel(Core.tp_language()), tone = Tone.Neutral) { ui.push(Screen.Settings) },
    ),
)

private fun card(ui: PanelActions): PanelContent {
    fun section(label: String, screen: Screen) = Row(label, act = { ui.push(screen) })
    return PanelContent(
        cardLabel(Core.tp_language()),
        listOf(
            section(profileLabel(Core.tp_language()), Screen.Profile),
            section(Core.tp_personality_title(), Screen.Personality),
            section(Core.tp_daily_title(), Screen.Daily),
            section(Core.tp_box_title(), Screen.Box),
            section(Core.tp_battle_title(), Screen.Battle),
            section(Core.tp_medals_line(), Screen.Medals),
            section(Core.tp_progress_title(), Screen.Progress),
            section(Core.tp_expedition_title(), Screen.Expedition),
        ),
    )
}

private fun profile(ui: PanelActions): PanelContent {
    val species = if (Core.tp_has_nick() != 0) Core.tp_species_name() else ""
    return PanelContent(
        profileLabel(Core.tp_language()),
        listOf(
            Row(Core.tp_name(), species),
            Row(Core.tp_streak_line()),
            Row("${Core.tp_bond_label()} ${Core.tp_bond()}", bar = ratio(Core.tp_bond(), 100)),
            Row(Core.tp_info_line()),
            Row(renameLabel(Core.tp_language()), tone = Tone.Neutral) { ui.rename() },
        ),
    )
}

private fun personality(): PanelContent {
    val tone = when (Core.tp_personality_kind()) {
        1 -> Tone.Warn
        2 -> Tone.Danger
        3 -> Tone.Blue
        4 -> Tone.Neutral
        else -> Tone.Ok
    }
    val records = listOf(
        Core.tp_ball_record_label() to Core.tp_game_high(),
        Core.tp_catch_record_label() to Core.tp_catch_high(),
        Core.tp_memo_record_label() to Core.tp_memo_high(),
        Core.tp_clean_record_label() to Core.tp_clean_high(),
        Core.tp_type_record_label() to Core.tp_type_high(),
        Core.tp_battle_title() to Core.tp_best_battle_streak(),
    ).map { (label, value) -> Row("$label $value") }
    return PanelContent(
        Core.tp_personality_title(),
        listOf(
            Row(Core.tp_personality_name(), Core.tp_personality_hint(), tone),
            Row("${Core.tp_bond_label()} ${Core.tp_bond()}", bar = ratio(Core.tp_bond(), 100)),
            Row(Core.tp_personality_age_line()),
            Row(Core.tp_records_title()),
        ) + records,
    )
}

private fun daily(): PanelContent {
    Core.tp_ensure_daily_goals()
    val goals = (0 until Core.tp_daily_goal_count()).map { i ->
        val target = Core.tp_daily_goal_target(i)
        val done = Core.tp_daily_goal_complete(i) != 0
        val progress = Core.tp_daily_goal_progress(i)
        Row(
            Core.tp_daily_goal_label(i),
            if (done) "✓ " + Core.tp_done_text() else "$progress/$target",
            tone = if (done) Tone.Ok else null,
            bar = if (done) null else ratio(progress, target),
        )
    }
    return PanelContent(
        Core.tp_daily_title(),
        listOf(Row(Core.tp_day_phase_label())) + goals + Row(Core.tp_daily_reward_line()),
    )
}

private fun box(ui: PanelActions): PanelContent {
    val rows = mutableListOf(
        Row(Core.tp_caught_count_line(), Core.tp_known_count_line()),
        Row(Core.tp_dex_goal_line()),
    )
    if (Core.tp_caught_count() == 0) {
        rows += Row(Core.tp_no_catches_text())
    } else {
        rows += Row(Core.tp_box_sort_label(), tone = Tone.Neutral) {
            Core.tp_cycle_box_sort()
            ui.changed(SFX_TAP)
        }
        for (i in 0 until Core.tp_caught_count()) {
            val dex = Core.tp_box_dex_at(i)
            if (dex <= 0) break
            val number = "#%03d".format(java.util.Locale.ROOT, dex)
            val raised = Core.tp_dex_registered(dex) != 0
            rows += Row(
                Core.tp_dex_name(dex),
                if (raised) "$number · " + Core.tp_raised_mark_text() else number,
            )
        }
    }
    return PanelContent(Core.tp_box_title(), rows)
}

private fun battle(ui: PanelActions): PanelContent {
    fun stat(index: Int, value: Int, max: Int) =
        Row("${Core.tp_stat_label(index)} $value", bar = ratio(value, max))
    return PanelContent(
        Core.tp_battle_title(),
        listOf(
            stat(0, Core.tp_atk_stat(), 260),
            stat(1, Core.tp_def_stat(), 260),
            stat(2, Core.tp_spe_stat(), 260),
            stat(3, Core.tp_weight(), 100),
            Row(Core.tp_wild_battle_text(), tone = Tone.Blue) {
                if (Core.tp_battle_can_start() != 0) ui.fight() else ui.deny()
            },
            Row(Core.tp_train_button_text(), tone = Tone.Danger) { ui.train() },
            Row(Core.tp_battle_record_line()),
            Row(Core.tp_battle_streak_line()),
            Row(Core.tp_battle_best_line()),
        ),
    )
}

private fun medals() = PanelContent(
    Core.tp_medals_line(),
    (0 until Core.tp_medal_count()).map {
        val got = Core.tp_has_medal(it) != 0
        Row(
            (if (got) "✓ " else "") + Core.tp_medal_description(it),
            tone = if (got) Tone.Ok else null,
        )
    },
)

private fun progress() = PanelContent(
    Core.tp_progress_title(),
    listOf(
        Row(Core.tp_level_line()),
        Row(
            Core.tp_next_level_line(),
            bar = ratio(Core.tp_minutes_into_level(), Core.tp_minutes_per_level()),
        ),
        Row(
            Core.tp_evolution_status(),
            Core.tp_evolution_label(),
            tone = when (Core.tp_evolution_status_kind()) {
                1 -> Tone.Ok
                2 -> Tone.Danger
                else -> null
            },
        ),
        Row(
            Core.tp_mistakes_line(),
            tone = if (Core.tp_care_mistakes() > 0) Tone.Danger else null,
        ),
    ),
)

private fun expedition(ui: PanelActions): PanelContent {
    val rows = mutableListOf<Row>()
    val state = when {
        Core.tp_expedition_ready() != 0 -> 2
        Core.tp_expedition_active() != 0 -> 1
        else -> 0
    }
    when {
        state == 2 -> {
            rows += Row(Core.tp_expedition_found_line())
            rows += Row(Core.tp_expedition_claim_text(), tone = Tone.Ok) {
                Core.tp_claim_expedition()
                ui.changed(SFX_MEDAL)
            }
        }
        state == 1 ->
            rows += Row(Core.tp_expedition_back_in_line(), Core.tp_expedition_wait_text())
        else -> {
            if (Core.tp_expedition_inventory_full() != 0) {
                rows += Row(Core.tp_expedition_inventory_full_text())
            } else if (Core.tp_energy() < 12) {
                rows += Row(Core.tp_expedition_need_energy_text())
            }
            val tones = listOf(Tone.Ok, Tone.Blue, Tone.Danger)
            for (i in 0 until 3) {
                val can = Core.tp_expedition_can_start(i) != 0
                rows += Row(
                    Core.tp_expedition_duration_label(i),
                    Core.tp_expedition_cost_label(i),
                    tone = if (can) tones[i] else Tone.Neutral,
                ) {
                    if (Core.tp_expedition_can_start(i) != 0) {
                        Core.tp_start_expedition(i)
                        ui.changed(SFX_TAP)
                    } else {
                        ui.deny()
                    }
                }
            }
        }
    }
    // Waiting or found, the first line does nothing; idle, the inventory heading.
    val rest = if (state == 0) rows.size else 0
    rows += Row(Core.tp_inventory_title())
    for (item in 0 until 4) {
        val count = Core.tp_expedition_item_count(item)
        rows += Row("${Core.tp_expedition_item_label(item)} x$count") {
            when {
                Core.tp_expedition_item_count(item) == 0 -> ui.deny()
                item == 3 -> ui.push(Screen.TrainChoice)
                else -> {
                    Core.tp_use_expedition_item(item)
                    ui.changed(SFX_TAP)
                }
            }
        }
    }
    return PanelContent(Core.tp_expedition_title(), rows, state, rest)
}

private fun trainChoice(ui: PanelActions): PanelContent {
    val tones = listOf(Tone.Danger, Tone.Blue, Tone.Warn)
    return PanelContent(
        Core.tp_train_choice_title(),
        (0 until 3).map { stat ->
            val usable = Core.tp_train_stat_usable(stat) != 0
            Row(
                Core.tp_train_stat_label(stat),
                if (usable) "+2" else Core.tp_train_maxed_text(),
                tone = if (usable) tones[stat] else Tone.Neutral,
            ) {
                if (Core.tp_train_stat_usable(stat) != 0) {
                    Core.tp_use_train_item(stat)
                    ui.changed(SFX_TAP)
                    ui.back()
                } else {
                    ui.deny()
                }
            }
        },
    )
}

private fun settings(ui: PanelActions) = PanelContent(
    settingsLabel(Core.tp_language()),
    listOf(
        Row(
            soundTitle(Core.tp_language()),
            soundValue(ui.soundMode(), Core.tp_language()),
            Tone.Neutral,
        ) { ui.cycleSound() },
        Row(
            Core.tp_lang_label(),
            LANGUAGE_CODES.getOrElse(Core.tp_language()) { "?" },
            Tone.Neutral,
        ) { ui.cycleLanguage() },
        Row(
            noticesTitle(Core.tp_language()),
            yesNo(ui.noticesOn(), Core.tp_language()),
            Tone.Neutral,
        ) { ui.toggleNotices() },
        Row(
            contentTitle(Core.tp_language()),
            ui.download().let { downloadValue(it.kind, it.percent, Core.tp_language()) },
            Tone.Neutral,
        ) { ui.toggleDownload() },
        Row(helpLabel(Core.tp_language()), tone = Tone.Neutral) { ui.help() },
    ),
)
