// The wild encounter: the invitation over the idle screen, the fight and its
// result. A port of web/battle.js, moved in from the edges of a round screen.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import com.itamapoke.wear.battle.BattleButton
import com.itamapoke.wear.battle.BattleStep
import com.itamapoke.wear.battle.Encounter
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.panel.shortBattleLabel
import com.itamapoke.wear.panel.shortLevel

private const val GROUND = 292f

internal fun PetRenderer.drawWildPrompt(c: Canvas, encounter: Encounter) {
    roundRect(c, 82f, 156f, 302f, 184f, 18f, Palette.white)
    outline(c, 82f, 156f, 302f, 184f, 18f, Palette.ink, 2f)
    write(c, TextSlot.PromptTitle, Core.tp_battle_wild_question_text(), color = Palette.ink)
    val line = "${Core.tp_dex_name(Core.tp_wild_prompt_dex())} Lv.${Core.tp_wild_prompt_level()}"
    write(c, TextSlot.PromptLine, line, color = Palette.ink)
    button(c, BattleButton.Later, Tone.Neutral, TextSlot.PromptLater, Core.tp_battle_later_text(), encounter)
    button(c, BattleButton.Fight, Tone.Danger, TextSlot.PromptFight, Core.tp_battle_fight_text(), encounter)
}

internal fun PetRenderer.drawBattle(
    c: Canvas,
    nowMs: Long,
    hour: Int,
    encounter: Encounter,
) {
    val night = Scene.isNight(hour, false)
    val species = Core.tp_species_id()
    Scene.draw(c, nowMs, hour, night, Core.tp_dex_biome(species))
    val wild = Core.tp_battle_wild_dex()
    val over = Core.tp_battle_resolved() != 0

    write(c, TextSlot.BattleTitle, Core.tp_battle_title_text(), night, plate = true)
    write(c, TextSlot.PlayerLabel, shortLevel(Core.tp_battle_player_label()), night, plate = true)
    write(c, TextSlot.EnemyLabel, shortLevel(Core.tp_battle_enemy_label()), night, plate = true)
    hpBar(c, 44f, Core.tp_battle_player_hp(), Core.tp_battle_player_max_hp(), Palette.barOk)
    hpBar(c, 282f, Core.tp_battle_enemy_hp(), Core.tp_battle_enemy_max_hp(), Palette.barBad)
    // Already in the Pokedex: the same small mark as the web build.
    if (Core.tp_battle_wild_already_caught() != 0) drawIcon(c, Icons.food, 238f, 148f, 1f)
    if (!over) {
        typeChip(c, TextSlot.PlayerType, species)
        typeChip(c, TextSlot.EnemyType, wild)
    }

    drawGrounded(c, petSprite(), 142f, GROUND, Act.idle, nowMs, maxScale = 3)
    val enemy = mons.sprite(wild, false)
    if (enemy != null) {
        drawGrounded(c, enemy, 324f, GROUND, Act.idle, nowMs, maxScale = 3)
    } else {
        write(c, TextSlot.EnemyMissing, "?", night, plate = true)
    }

    if (over) drawBattleResult(c, night, encounter) else drawBattleMoves(c, night, encounter)
}

private fun PetRenderer.drawBattleMoves(c: Canvas, night: Boolean, encounter: Encounter) {
    button(
        c, BattleButton.Run, Tone.Neutral, TextSlot.RunButton, Core.tp_battle_run_text(), encounter,
    )
    val message = Core.tp_battle_message()
    if (message.isNotEmpty()) {
        write(c, TextSlot.BattleMessage, message, night, plate = true)
        val damage = Core.tp_battle_last_enemy_damage()
        // What our side just lost, so it sits over our side.
        if (damage > 0) chip(c, TextSlot.BattleHurt, Tone.Danger, "-$damage")
    }
    write(c, TextSlot.BattleRound, Core.tp_battle_round_label(), night, plate = true)
    if (encounter.step == BattleStep.Attack) {
        button(
            c, BattleButton.Quick, Tone.Danger, TextSlot.QuickAttack,
            Core.tp_battle_quick_attack_text(), encounter,
        )
        button(
            c, BattleButton.Heavy, Tone.Warn, TextSlot.HeavyAttack,
            Core.tp_battle_heavy_attack_text(), encounter,
        )
    }
    button(c, BattleButton.Attack, Tone.Danger, TextSlot.Attack, Core.tp_battle_attack_text(), encounter)
    button(c, BattleButton.Dodge, Tone.Blue, TextSlot.Dodge, shortBattleLabel(Core.tp_battle_dodge_text()), encounter)
    button(c, BattleButton.Rest, Tone.Ok, TextSlot.Rest, shortBattleLabel(Core.tp_battle_rest_text()), encounter)
}

private fun PetRenderer.drawBattleResult(c: Canvas, night: Boolean, encounter: Encounter) {
    val won = Core.tp_battle_player_won() != 0
    write(c, TextSlot.BattleRounds, Core.tp_battle_rounds_line(), night, plate = true)
    chip(c, TextSlot.BattleResult, if (won) Tone.Ok else Tone.Danger, Core.tp_battle_result_text())
    write(c, TextSlot.BattleDamage, Core.tp_battle_damage_line(), night, plate = true)
    val extra = when {
        Core.tp_battle_catch_done() != 0 && Core.tp_battle_catch_tried() != 0 ->
            if (Core.tp_battle_catch_success() != 0) {
                Core.tp_battle_caught_ok_text()
            } else {
                Core.tp_battle_escaped_text()
            }
        won -> Core.tp_battle_reward_line()
        else -> Core.tp_battle_close_chance_text()
    }
    if (extra.isNotEmpty()) write(c, TextSlot.BattleExtra, extra, night, plate = true)

    if (encounter.step == BattleStep.Catch) {
        button(
            c, BattleButton.Catch, Tone.Ok, TextSlot.CatchWild,
            Core.tp_battle_catch_wild_text(), encounter,
        )
        button(
            c, BattleButton.Leave, Tone.Neutral, TextSlot.LeaveWild,
            Core.tp_battle_leave_wild_text(), encounter,
        )
    } else {
        button(c, BattleButton.Ok, Tone.Ok, TextSlot.BattleOk, Core.tp_battle_ok_text(), encounter)
    }
}

private fun PetRenderer.button(
    c: Canvas,
    button: BattleButton,
    tone: Tone,
    slot: TextSlot,
    label: String,
    encounter: Encounter,
) {
    roundRect(c, button.left, button.top, button.width, button.height, 13f, tone.fill)
    outline(c, button.left, button.top, button.width, button.height, 13f, Palette.ink, 2f)
    if (encounter.focused == button) {
        outline(
            c, button.left - 3, button.top - 3, button.width + 6, button.height + 6, 15f,
            Palette.ink, 6f,
        )
    }
    write(c, slot, label, color = tone.text)
}

private fun PetRenderer.chip(c: Canvas, slot: TextSlot, tone: Tone, value: String) {
    val half = Layout.textSize(slot.role) / 2 + 4
    roundRect(c, slot.left, slot.cy - half, slot.maxWidth, half * 2, 12f, tone.fill)
    write(c, slot, value, color = tone.text)
}

private fun PetRenderer.hpBar(c: Canvas, left: Float, hp: Int, max: Int, color: Int) {
    roundRect(c, left, 150f, 140f, 16f, 5f, Palette.track)
    val width = 140f * hp.coerceIn(0, maxOf(max, 1)) / maxOf(max, 1)
    if (width > 2f) roundRect(c, left, 150f, width, 16f, 5f, color)
    outline(c, left, 150f, 140f, 16f, 5f, Palette.ink, 1.5f)
}

/** The first type, on its colour, so the matchup can be read at a glance. */
private fun PetRenderer.typeChip(c: Canvas, slot: TextSlot, dex: Int) {
    val type = Core.tp_dex_type1(dex)
    val names = if (Core.tp_language() == 0) TYPE_NAMES_ES else TYPE_NAMES_EN
    if (type !in 1 until names.size) return
    val width = 110f
    val left = slot.left + slot.maxWidth / 2 - width / 2
    roundRect(c, left, slot.cy - 15, width, 30f, 12f, mix(TYPE_COLORS[type], Palette.white, 4, 8))
    outline(c, left, slot.cy - 15, width, 30f, 12f, Palette.ink, 1.5f)
    write(c, slot, names[type], color = Palette.ink)
}
