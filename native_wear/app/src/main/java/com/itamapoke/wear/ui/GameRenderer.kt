// The play menu, the five minigames and their result card, a port of the
// matching draw functions in web/main.js.
package com.itamapoke.wear.ui

import android.graphics.Canvas
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.games.Arcade
import com.itamapoke.wear.games.BallGame
import com.itamapoke.wear.games.CATCH_MS
import com.itamapoke.wear.games.CLEAN_MS
import com.itamapoke.wear.games.CatchGame
import com.itamapoke.wear.games.CleanGame
import com.itamapoke.wear.games.GameKind
import com.itamapoke.wear.games.MemoGame
import com.itamapoke.wear.games.MiniGame
import com.itamapoke.wear.games.SackGame
import com.itamapoke.wear.games.QUESTION_MS
import com.itamapoke.wear.games.TypeGame

internal fun PetRenderer.drawArcade(c: Canvas, nowMs: Long, hour: Int, arcade: Arcade) {
    val game = arcade.game ?: return drawGameMenu(c, arcade.menuFocus)
    val night = Scene.isNight(hour, false)
    Scene.draw(c, nowMs, hour, night, Core.tp_dex_biome(Core.tp_species_id()))
    if (game.over) return drawResult(c, arcade.kind, game, night)
    when (game) {
        is BallGame -> drawBall(c, game, nowMs, night)
        is CatchGame -> drawCatch(c, game, nowMs, night)
        is MemoGame -> drawMemo(c, game, nowMs, night, arcade.focusedPad)
        is CleanGame -> drawClean(c, game, nowMs, night)
        is TypeGame -> drawType(c, game, nowMs, night, arcade.focusedRow)
        is SackGame -> drawSack(c, game, nowMs, night)
        else -> Unit
    }
}

private fun PetRenderer.drawGameMenu(c: Canvas, focus: Int) {
    c.drawColor(Palette.bgDay)
    write(c, TextSlot.MenuTitle, Core.tp_play_title())
    for (kind in GameKind.menu) {
        val (tone, slot) = when (kind) {
            GameKind.Ball -> Tone.Danger to TextSlot.TileBall
            GameKind.Catch -> Tone.Warn to TextSlot.TileCatch
            GameKind.Memo -> Tone.Blue to TextSlot.TileMemo
            GameKind.Clean -> Tone.Ok to TextSlot.TileClean
            GameKind.Type -> Tone.Pink to TextSlot.TileType
            GameKind.Sack -> continue
        }
        roundRect(c, kind.left, kind.top, kind.width, kind.height, 14f, tone.fill)
        outline(c, kind.left, kind.top, kind.width, kind.height, 14f, Palette.ink, 2f)
        if (kind.ordinal == focus) {
            outline(c, kind.left - 3, kind.top - 3, kind.width + 6, kind.height + 6, 16f, Palette.ink, 6f)
        }
        write(c, slot, label(kind), color = tone.text)
    }
}

private fun label(kind: GameKind): String = when (kind) {
    GameKind.Ball -> Core.tp_ball_record_label()
    GameKind.Catch -> Core.tp_catch_record_label()
    GameKind.Memo -> Core.tp_memo_record_label()
    GameKind.Clean -> Core.tp_clean_record_label()
    GameKind.Type -> Core.tp_type_record_label()
    GameKind.Sack -> Core.tp_train_button_text()
}

private fun record(kind: GameKind): Int = when (kind) {
    GameKind.Ball -> Core.tp_game_high()
    GameKind.Catch -> Core.tp_catch_high()
    GameKind.Memo -> Core.tp_memo_high()
    GameKind.Clean -> Core.tp_clean_high()
    GameKind.Type -> Core.tp_type_high()
    GameKind.Sack -> Core.tp_strength_high()
}

private fun PetRenderer.drawResult(c: Canvas, kind: GameKind, game: MiniGame, night: Boolean) {
    val outcome = game.outcome ?: return
    val total = if (kind == GameKind.Sack) Core.tp_hits_line() else Core.tp_score_line(game.score)
    write(c, TextSlot.ResultScore, total, night, plate = true)
    val gain = when (kind) {
        GameKind.Memo -> Core.tp_def_gain_line(outcome.gain)
        GameKind.Clean -> Core.tp_hyg_gain_line(outcome.gain)
        GameKind.Type -> Core.tp_atk_gain_line(outcome.gain)
        GameKind.Sack -> Core.tp_strength_gain_line()
        else -> null
    }
    if (gain != null) write(c, TextSlot.ResultGain, gain, night, plate = true)
    val line = if (outcome.newHigh && game.score > 0) {
        Core.tp_new_record_text()
    } else {
        Core.tp_record_line(record(kind))
    }
    write(c, TextSlot.ResultRecord, line, night, plate = true)
    if (kind == GameKind.Ball || kind == GameKind.Catch) {
        val joy = if (game.score >= 10) Core.tp_great_joy_text() else Core.tp_plus_joy_text()
        write(c, TextSlot.ResultJoy, joy, night, plate = true)
    }
}

private fun PetRenderer.header(c: Canvas, title: String, record: Int, night: Boolean) {
    write(c, TextSlot.GameTitle, title, night, plate = true)
    write(c, TextSlot.GameRecord, Core.tp_rec_line(record), night, plate = true)
}

private fun PetRenderer.drawLives(c: Canvas, misses: Int) {
    for (i in 0 until 3) {
        val x = 205f + i * 28
        fill.color = if (i < 3 - misses) Palette.barBad else Palette.track
        c.drawCircle(x, 116f, 8f, fill)
        stroke.color = Palette.ink
        stroke.strokeWidth = 1.5f
        c.drawCircle(x, 116f, 8f, stroke)
    }
}

private fun PetRenderer.drawTimeBar(c: Canvas, top: Float, leftMs: Long, totalMs: Long) {
    roundRect(c, TP.cx - 140, top, 280f, 16f, 5f, Palette.track)
    val width = 280f * leftMs.coerceIn(0, totalMs) / totalMs
    if (width > 2f) roundRect(c, TP.cx - 140, top, width, 16f, 5f, Palette.barOk)
}

private fun PetRenderer.ripple(c: Canvas, x: Float, y: Float, radius: Float, color: Int) {
    stroke.color = color
    stroke.strokeWidth = 3f
    c.drawCircle(x, y, radius, stroke)
}

private fun PetRenderer.drawBall(c: Canvas, g: BallGame, nowMs: Long, night: Boolean) {
    write(c, TextSlot.GameTitle, "${g.score}", night, plate = true)
    write(c, TextSlot.GameRecord, Core.tp_rec_line(Core.tp_game_high()), night, plate = true)
    drawLives(c, g.misses)
    // The creature chases the ball.
    val sprite = petSprite()
    val wanted = when {
        g.ballX > g.petX + 4 -> Act.walkR
        g.ballX < g.petX - 4 -> Act.walkL
        else -> Act.idle
    }
    drawGrounded(c, sprite, g.petX, 394f, wanted, nowMs, maxScale = 3)
    val since = nowMs - g.hitAt
    if (g.hitAt != 0L && since < 260) ripple(c, g.hitX, g.hitY, 22f + since / 6f, HIT)
    drawIcon(c, Icons.play, g.ballX - 24, g.ballY - 24, 3f)
}

private fun PetRenderer.drawCatch(c: Canvas, g: CatchGame, nowMs: Long, night: Boolean) {
    header(c, Core.tp_catch_title(), Core.tp_catch_high(), night)
    drawLives(c, g.misses)
    fill.color = Palette.white
    c.drawCircle(g.targetX, g.targetY, 34f, fill)
    ripple(c, g.targetX, g.targetY, 34f, Palette.barWarn)
    drawIcon(c, Icons.berries[g.icon], g.targetX - 24, g.targetY - 24, 3f)
    drawTimeBar(c, 362f, g.runUntil - nowMs, CATCH_MS)
    val since = nowMs - g.hitAt
    if (g.hitAt != 0L && since < 220) ripple(c, g.hitX, g.hitY, 42f + since / 8f, Palette.barWarn)
}

private fun PetRenderer.drawMemo(c: Canvas, g: MemoGame, nowMs: Long, night: Boolean, focus: Int) {
    header(c, Core.tp_round_line(g.score + 1), Core.tp_memo_high(), night)
    val colors = intArrayOf(Palette.barBad, Palette.barWarn, PAD_BLUE, Palette.barOk)
    val lit = if (g.showing) g.activePad else if (g.failing) g.hintPad else -1
    val ink = if (night) Palette.inkNight else Palette.ink
    for (i in 0 until 4) {
        val x = MemoGame.padX[i]
        val y = MemoGame.padY[i]
        fill.color = if (i == lit) mix(colors[i], Palette.white, 5, 8) else colors[i]
        c.drawCircle(x, y, 48f, fill)
        ripple(c, x, y, 50f, ink)
        if (i == lit) ripple(c, x, y, 56f + (nowMs / 70 % 5), colors[i])
        if (i == g.flashPad && nowMs < g.flashUntil) {
            ripple(c, x, y, 60f, if (g.flashGood) Palette.barOk else Palette.barBad)
        }
        // Where the bezel is: the button presses this pad.
        if (!g.showing && !g.failing && i == focus) {
            stroke.color = ink
            stroke.strokeWidth = 8f
            c.drawCircle(x, y, 56f, stroke)
        }
    }
    val phase = when {
        g.failing -> Core.tp_memo_wrong_text()
        g.showing -> Core.tp_memo_watch_text()
        else -> Core.tp_memo_turn_line(g.answered, g.sequence.size)
    }
    write(c, TextSlot.MemoPhase, phase, night, plate = true)
}

private fun PetRenderer.drawClean(c: Canvas, g: CleanGame, nowMs: Long, night: Boolean) {
    header(c, Core.tp_clean_title(), Core.tp_clean_high(), night)
    drawLives(c, g.misses)
    drawTimeBar(c, 362f, g.until - nowMs, CLEAN_MS)
    for (spot in g.spots) {
        val (x, y) = spot ?: continue
        fill.color = DIRT
        c.drawCircle(x, y, 28f, fill)
        ripple(c, x, y, 28f, Palette.ink)
        fill.color = GRIME
        c.drawCircle(x - 8, y - 8, 5f, fill)
        c.drawCircle(x + 10, y + 4, 6f, fill)
    }
    val since = nowMs - g.hitAt
    if (g.hitAt != 0L && since < 220) ripple(c, g.hitX, g.hitY, 42f + since / 8f, Palette.barOk)
}

private fun PetRenderer.drawType(c: Canvas, g: TypeGame, nowMs: Long, night: Boolean, focus: Int) {
    header(c, Core.tp_type_title(), Core.tp_type_high(), night)
    // The lives sit beside the type so the record line stays readable.
    for (i in 0 until 3) {
        fill.color = if (i < 3 - g.misses) Palette.barBad else Palette.track
        c.drawCircle(98f, 132f + i * 22, 8f, fill)
    }
    val names = if (Core.tp_language() == 0) TYPE_NAMES_ES else TYPE_NAMES_EN
    val ink = if (night) Palette.inkNight else Palette.ink
    fun chip(left: Float, top: Float, width: Float, height: Float, type: Int, eighths: Int) {
        roundRect(c, left, top, width, height, 14f, mix(TYPE_COLORS[type], Palette.white, eighths, 8))
        outline(c, left, top, width, height, 14f, ink, 2f)
    }
    chip(118f, 126f, 230f, 54f, g.enemy, 4)
    write(c, TextSlot.TypeEnemy, names[g.enemy], color = Palette.ink)
    val slots = listOf(TextSlot.Row0, TextSlot.Row1, TextSlot.Row2)
    g.choices.forEachIndexed { i, type ->
        val top = TypeGame.rowTop(i)
        chip(88f, top, 290f, 52f, type, 5)
        if (i == focus) outline(c, 84f, top - 4, 298f, 60f, 17f, ink, 6f)
        write(c, slots[i], names[type], color = Palette.ink)
    }
    drawTimeBar(c, 394f, g.until - nowMs, QUESTION_MS)
}

private fun PetRenderer.drawSack(c: Canvas, g: SackGame, nowMs: Long, night: Boolean) {
    header(c, Core.tp_train_button_text(), Core.tp_strength_high(), night)
    val ink = if (night) Palette.inkNight else Palette.ink
    // The bag swings from the hit and settles.
    val since = nowMs - g.hitAt
    val swing = if (g.hitAt != 0L && since < 300) {
        (22f * (1f - since / 300f) * kotlin.math.sin(since * 0.05)).toFloat()
    } else {
        0f
    }
    val x = TP.cx + swing
    fill.color = ink
    c.drawRect(x - 4, 108f, x + 4, 138f, fill)
    roundRect(c, x - 42, 134f, 84f, 130f, 26f, BAG)
    roundRect(c, x - 42, 134f, 84f, 22f, 11f, BAG_BAND)
    fill.color = BAG_BAND
    c.drawRect(x - 42, 196f, x + 42, 202f, fill)
    outline(c, x - 42, 134f, 84f, 130f, 26f, ink, 2f)
    write(c, TextSlot.SackCount, "${g.score}", night, plate = true)
    write(c, TextSlot.SackHint, Core.tp_hit_fast_text(), night, plate = true)
    drawTimeBar(c, 362f, g.msLeft, 10_000L)
}

/** [a] moved [num]/[den] of the way to [b]. */
internal fun mix(a: Int, b: Int, num: Int, den: Int): Int {
    fun channel(shift: Int): Int {
        val from = (a shr shift) and 0xFF
        val to = (b shr shift) and 0xFF
        return from + (to - from) * num / den
    }
    return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

private val BAG = 0xFFB53A3A.toInt()
private val BAG_BAND = 0xFF7E2828.toInt()
private val HIT = 0xFFFFE79F.toInt()
private val PAD_BLUE = rgb565ToArgb(0x4C98)
private val DIRT = 0xFF8A6645.toInt()
private val GRIME = 0xFF62452E.toInt()

// main.js's TYPE_NAMES: English in every language but Spanish, as there.
internal val TYPE_NAMES_EN = listOf(
    "", "NORMAL", "FIRE", "WATER", "ELEC", "GRASS", "ICE", "FIGHT", "POISON", "GROUND", "FLY",
    "PSY", "BUG", "ROCK", "GHOST", "DRAGON", "DARK", "STEEL", "FAIRY",
)
internal val TYPE_NAMES_ES = listOf(
    "", "NORMAL", "FUEGO", "AGUA", "ELEC", "PLANTA", "HIELO", "LUCHA", "VENENO", "TIERRA", "VOLAD",
    "PSIQ", "BICHO", "ROCA", "FANTAS", "DRAGON", "SINIES", "ACERO", "HADA",
)
internal val TYPE_COLORS = intArrayOf(
    0x8C4D, 0x8C4D, 0xEA87, 0x4C98, 0xBCA1, 0x3C49, 0x5D99, 0xA2A5, 0x8A73, 0xB447, 0x8D7F,
    0xD28F, 0x7CC4, 0x9407, 0x6B33, 0x5A5F, 0x5ACB, 0xA534, 0xF3B7,
).map { rgb565ToArgb(it) }.toIntArray()
