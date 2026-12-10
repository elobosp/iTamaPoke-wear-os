// Draws the starter picker and the idle screen in the 466-unit square, a port
// of web/main.js (draw, drawStarterSelect, drawEgg, drawPet, drawBar,
// drawFeedMenu) with watch-sized text. Reads the core directly, once a frame.
package com.itamapoke.wear.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.itamapoke.wear.assets.MonsDir
import com.itamapoke.wear.assets.Tpk2
import com.itamapoke.wear.assets.Tpk2Sprite
import com.itamapoke.wear.battle.BattleStep
import com.itamapoke.wear.battle.Encounter
import com.itamapoke.wear.games.Arcade
import com.itamapoke.wear.core.Core

/** Screen state the core knows nothing about. */
data class SceneUi(
    val focus: Int,
    val feedOpen: Boolean,
    val foodFocus: Int,
    val starterPage: Int,
    val starterSelected: Int?,
    val pose: Pose,
    val bath: Bath,
    val cta: Cta?,
    val dialog: Dialog?,
    val dialogFocus: Int,
    val arcade: Arcade?,
    val encounter: Encounter,
    /** The species being read, its page and its cry's progress. */
    val dexDetail: Int?,
    val dexPage: Int,
    val cryProgress: Float?,
    val nameFocused: Boolean,
    /** The tutorial page on top of everything, if any. */
    val tip: Int?,
)

private val BUBBLE_EDGE = rgb565ToArgb(0x7E3D)

/** In the order tp_set_language takes them. */
val LANGUAGE_CODES = listOf("ES", "EN", "FR", "DE", "IT", "PT", "KR", "kr")


class PetRenderer(internal val mons: MonsDir) {
    internal val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    internal val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    internal val pixels = Paint().apply { isFilterBitmap = false }
    internal val box = RectF()

    private data class FrameKey(val sprite: Tpk2Sprite, val act: Int, val frame: Int)

    private val frames = object : LinkedHashMap<FrameKey, Bitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<FrameKey, Bitmap>) = size > 48
    }
    private val icons = HashMap<PixelIcon, Bitmap>()

    fun draw(c: Canvas, nowMs: Long, hour: Int, ui: SceneUi) {
        when {
            ui.tip != null -> drawTutorial(c, ui.tip, Core.tp_language())
            Core.tp_awaiting_starter() != 0 -> drawStarters(c, ui.starterPage, ui.starterSelected)
            ui.dexDetail != null ->
                drawDexDetail(c, nowMs, ui.dexDetail, ui.dexPage, ui.cryProgress)
            ui.arcade != null -> drawArcade(c, ui.arcade.clock(nowMs), hour, ui.arcade)
            ui.encounter.fighting -> drawBattle(c, nowMs, hour, ui.encounter)
            Core.tp_ceremony() != 0 || Core.tp_evolving_now() != 0 -> drawCeremony(c, nowMs, hour)
            else -> drawIdle(c, nowMs, hour, ui)
        }
    }

    private fun drawStarters(c: Canvas, page: Int, selected: Int?) {
        c.drawColor(Palette.bgDay)
        write(c, TextSlot.StarterTitle, Core.tp_choose_starter_title())
        val language = Core.tp_language()
        write(c, TextSlot.Generation, if (language >= 6) "${page + 1}세대" else "GEN ${page + 1}")

        roundRect(c, TP.pillLeft, TP.pillTop, TP.pillWidth, TP.pillHeight, 10f, Palette.white)
        outline(c, TP.pillLeft, TP.pillTop, TP.pillWidth, TP.pillHeight, 10f, Palette.ink, 2f)
        write(c, TextSlot.Language, "${LANGUAGE_CODES.getOrElse(language) { "?" }} >")

        val count = Core.tp_starter_count()
        val first = page * TP.rows
        for (row in 0 until minOf(TP.rows, count - first)) {
            val dex = Core.tp_starter_dex(first + row)
            val top = Layout.starterRowTop(row)
            roundRect(c, TP.rowLeft, top, TP.rowWidth, TP.rowHeight, 14f, Palette.white)
            val accent = rgb565ToArgb(Core.tp_dex_accent(dex))
            outline(c, TP.rowLeft, top, TP.rowWidth, TP.rowHeight, 14f, accent, 4f)
            if (selected == first + row) {
                outline(
                    c, TP.rowLeft - 5f, top - 5f, TP.rowWidth + 10f, TP.rowHeight + 10f,
                    18f, Palette.ink, 6f,
                )
            }
            drawThumb(c, mons.sprite(dex, false), 80f, top + 4f, 64f)
            write(c, starterSlots[row], Core.tp_dex_name(dex), centred = false)
        }

        val pages = (count + TP.rows - 1) / TP.rows
        for (i in 0 until pages) {
            val x = TP.cx + (i - (pages - 1) / 2f) * 26f
            fill.color = Palette.ink
            stroke.color = Palette.ink
            stroke.strokeWidth = 2f
            if (i == page) c.drawCircle(x, 404f, 8f, fill) else c.drawCircle(x, 404f, 6f, stroke)
        }
    }

    private fun drawIdle(c: Canvas, nowMs: Long, hour: Int, ui: SceneUi) {
        val egg = Core.tp_is_egg() != 0
        val sleeping = Core.tp_sleeping() != 0
        val night = Scene.isNight(hour, sleeping)
        val ink = if (night) Palette.inkNight else Palette.ink
        val species = Core.tp_species_id()
        Scene.draw(c, nowMs, hour, night, if (egg) 0 else Core.tp_dex_biome(species))

        val header = Core.tp_header_name()
        write(c, TextSlot.Header, header, night, plate = true)
        if (ui.nameFocused && !sleeping && !ui.feedOpen && ui.encounter.step == null) {
            outline(c, TP.cx - 140f, 44f, 280f, 44f, 14f, ink, 6f)
        }
        val status = if (egg) Core.tp_egg_message() else Core.tp_status_message()
        write(c, TextSlot.Status, status, night, plate = true)

        if (egg) {
            drawEgg(c, Core.tp_egg_cracks())
            panel(c, night)
            val rarity = Core.tp_egg_rarity_label()
            if (rarity.isNotEmpty()) write(c, TextSlot.EggRarity, rarity, night)
            write(c, TextSlot.Pokedex, Core.tp_pokedex_line(), night)
            return
        }

        drawStreak(c, night)
        drawExpeditionChip(c)
        drawPet(c, ui.pose, petSprite(), species, night)
        drawBath(c, nowMs, ui.bath)
        if (Core.tp_show_heart() != 0) drawIcon(c, Icons.heart, ui.pose.x + 50f, 114f, 2f)
        for (i in 0 until Core.tp_poops()) drawIcon(c, Icons.poop, 36f + i * 46f, 244f, 2f)

        panel(c, night)
        drawBar(c, TextSlot.BarTopLeft, 0, Core.tp_fullness(), night)
        drawBar(c, TextSlot.BarTopRight, 1, Core.tp_joy(), night)
        drawBar(c, TextSlot.BarBottomLeft, 2, Core.tp_energy(), night)
        drawBar(c, TextSlot.BarBottomRight, 3, Core.tp_hygiene(), night)

        val half = TP.btnHalf
        // Asleep the button can only wake, so the ring says so.
        val focused = if (sleeping) Action.Light.ordinal else ui.focus
        for (action in Action.values()) {
            val left = action.x - half
            val top = action.y - half
            if (!sleeping) roundRect(c, left, top, half * 2, half * 2, 14f, Palette.white)
            outline(c, left, top, half * 2, half * 2, 14f, ink, 2f)
            if (!sleeping || action == Action.Light) {
                drawIcon(c, iconOf(action), action.x - 16f, action.y - 16f, 2f)
            }
            // One ring at a time: a menu or an invitation on top has its own.
            val covered = ui.feedOpen || ui.encounter.step != null
            if (!covered && action.ordinal == focused) {
                outline(c, left - 3f, top - 3f, half * 2 + 6f, half * 2 + 6f, 16f, ink, 6f)
            }
        }

        drawBanner(c)
        ui.cta?.let {
            drawCta(c, nowMs, it, focused = !ui.feedOpen && focused == Action.values().size)
        }
        if (sleeping) write(c, TextSlot.Sleeping, "Zz", night = true)
        if (ui.feedOpen) drawFeedMenu(c, ui.foodFocus)
        ui.dialog?.let { drawDialog(c, it, ui.dialogFocus) }
        if (ui.encounter.step == BattleStep.Prompt) drawWildPrompt(c, ui.encounter)
    }

    /** Flame and days in a row of care, above the name. */
    private fun drawStreak(c: Canvas, night: Boolean) {
        val days = Core.tp_streak()
        if (days < 1) return
        val x = TP.cx - 36f
        val path = Path()
        fun flame(top: Float, half: Float, color: Int) {
            path.rewind()
            path.moveTo(x + 8f, top)
            path.lineTo(x + 8f - half, 38f)
            path.lineTo(x + 8f + half, 38f)
            path.close()
            fill.color = color
            c.drawPath(path, fill)
        }
        flame(18f, 9f, Palette.barBad)
        flame(26f, 5f, Palette.barWarn)
        write(c, TextSlot.Streak, days.toString(), night, centred = false, plate = true)
    }

    private fun drawExpeditionChip(c: Canvas) {
        val tone = when (Core.tp_expedition_hud_state()) {
            1 -> Tone.Blue
            2 -> Tone.Ok
            3 -> Tone.Warn
            else -> return
        }
        roundRect(
            c, Layout.expeditionLeft, Layout.expeditionTop,
            Layout.expeditionWidth, Layout.expeditionHeight, 10f, tone.fill,
        )
        write(c, TextSlot.ExpHud, Core.tp_expedition_hud_label(), color = tone.text)
    }

    /** A new medal or a streak milestone, for as long as the core says. */
    private fun drawBanner(c: Canvas) {
        val medal = if (Core.tp_show_medal() != 0) Core.tp_new_medal_name() else ""
        val (title, detail) = when {
            medal.isNotEmpty() -> Core.tp_medal_banner_title() to medal
            Core.tp_show_milestone() != 0 -> Core.tp_milestone_title() to Core.tp_milestone_line()
            else -> return
        }
        roundRect(c, 73f, 150f, 320f, 96f, 16f, Palette.barWarn)
        outline(c, 73f, 150f, 320f, 96f, 16f, Palette.ink, 2f)
        write(c, TextSlot.BannerTitle, title, color = Palette.ink)
        write(c, TextSlot.BannerDetail, detail, color = Palette.ink)
    }

    /** The pulsing button for an evolution or an ending. */
    private fun drawCta(c: Canvas, nowMs: Long, cta: Cta, focused: Boolean) {
        val evolve = cta == Cta.Evolve
        val tone = when (cta) {
            Cta.Evolve -> Tone.Danger
            Cta.Farewell -> Tone.Warn
            Cta.Runaway -> Tone.Gloom
        }
        val pulse = (if (evolve) 5 else 4) * kotlin.math.sin(nowMs * 0.005).toFloat()
        val left = (if (evolve) TP.evoLeft else TP.farLeft) - pulse
        val top = (if (evolve) TP.evoTop else TP.farTop) - pulse
        val width = (if (evolve) TP.evoWidth else TP.farWidth) + pulse * 2
        val height = (if (evolve) TP.evoHeight else TP.farHeight) + pulse * 2
        roundRect(c, left, top, width, height, 18f, tone.fill)
        outline(c, left, top, width, height, 18f, Palette.white, 3f)
        if (focused) {
            outline(c, left - 5, top - 5, width + 10, height + 10, 22f, Palette.ink, 6f)
        }
        val (slot, label) = when (cta) {
            Cta.Evolve -> TextSlot.CtaEvolve to Core.tp_evolve_button_text()
            Cta.Farewell -> TextSlot.CtaEnding to Core.tp_farewell_button_text()
            Cta.Runaway -> TextSlot.CtaEnding to Core.tp_runaway_button_text()
        }
        write(c, slot, label, color = tone.text)
    }

    private fun drawDialog(c: Canvas, dialog: Dialog, focus: Int) {
        roundRect(c, TP.dialogLeft, TP.dialogTop, TP.dialogWidth, TP.dialogHeight, 18f, Palette.white)
        outline(c, TP.dialogLeft, TP.dialogTop, TP.dialogWidth, TP.dialogHeight, 18f, Palette.ink, 2f)
        val title: String
        val answers: List<Pair<String, Tone>>
        when (dialog) {
            Dialog.Evolve -> {
                title = Core.tp_evolve_question()
                answers = listOf(
                    Core.tp_evolve_button_text() to Tone.Danger,
                    Core.tp_evolve_keep_text() to Tone.Neutral,
                )
            }
            Dialog.Farewell -> {
                title = Core.tp_farewell_question()
                answers = listOf(
                    Core.tp_farewell_go_text() to Tone.Warn,
                    Core.tp_farewell_stay_text() to Tone.Ok,
                )
            }
            Dialog.Runaway -> {
                // The big button only states how it feels; yes and no need a question.
                title = Core.tp_release_question()
                answers = listOf(
                    Core.tp_yes_text() to Tone.Danger,
                    Core.tp_no_text() to Tone.Neutral,
                )
            }
            Dialog.Release -> {
                title = Core.tp_release_question()
                answers = listOf(
                    Core.tp_yes_text() to Tone.Danger,
                    Core.tp_no_text() to Tone.Neutral,
                )
            }
        }
        write(c, TextSlot.DialogTitle, title)
        // [answers] is yes then no; which row each takes depends on the dialog.
        answers.forEachIndexed { answer, (label, tone) ->
            val i = if (answer == 0) dialog.acceptRow else dialog.safeRow
            val top = Layout.answerTop(i)
            roundRect(c, TP.answerLeft, top, TP.answerWidth, TP.answerHeight, 14f, tone.fill)
            if (i == focus) {
                outline(
                    c, TP.answerLeft - 4, top - 4, TP.answerWidth + 8, TP.answerHeight + 8,
                    17f, Palette.ink, 5f,
                )
            }
            write(c, if (i == 0) TextSlot.Answer0 else TextSlot.Answer1, label, color = tone.text)
        }
        // The evolve button appears on level alone; say why it would refuse.
        if (dialog == Dialog.Evolve && Core.tp_evolution_status_kind() == 2) {
            write(c, TextSlot.DialogNote, Core.tp_evolution_status())
        }
    }

    /** The current creature's sheet, null if its file was never pushed. */
    fun petSprite(): Tpk2Sprite? {
        // The header starts with "*" for a shiny (S_NAME_FMT); the core has no
        // other export for the current creature.
        return mons.sprite(Core.tp_species_id(), Core.tp_header_name().startsWith("*"))
    }

    private fun drawPet(c: Canvas, pose: Pose, sprite: Tpk2Sprite?, species: Int, night: Boolean) {
        val act = if (sprite?.has(pose.act) == true) pose.act else Act.idle
        val a = sprite?.actions?.get(act)
        if (sprite == null || a == null) {
            // No file pushed for this species: say which creature it is.
            text.textSize = 96f
            text.textAlign = Paint.Align.CENTER
            text.color = if (night) Palette.inkNight else Palette.ink
            c.drawText("?", TP.cx, TP.petCY + 30f, text)
            write(c, TextSlot.FallbackName, Core.tp_dex_name(species), night, plate = true)
            return
        }
        val frame = Tpk2.frameIndexAt(a, pose.elapsedMs, pose.loop)
        val bitmap = bitmapOf(sprite, act, frame) ?: return
        val scale = Tpk2.scaleFor(sprite, a)
        val width = a.w * scale.toFloat()
        val left = pose.x - width / 2
        val top = TP.petGround - (if (a.base > 0) a.base else a.h) * scale.toFloat() + pose.yOffset
        box.set(left, top, left + width, top + a.h * scale.toFloat())
        c.drawBitmap(bitmap, null, box, pixels)
    }

    /** Bubbles that sway and drift up, then pop into sparkles. */
    private fun drawBath(c: Canvas, nowMs: Long, bath: Bath) {
        val left = bath.remaining(nowMs)
        if (left == 0L) return
        if (left > 800) {
            val t = nowMs / 220.0
            val rise = (BATH_MS - left) / 90f
            for (b in bath.bubbles) {
                val x = b.x + (kotlin.math.sin(t + b.phase) * 6).toFloat()
                val y = b.y - rise
                fill.color = Palette.white
                c.drawCircle(x, y, b.r, fill)
                stroke.color = BUBBLE_EDGE
                stroke.strokeWidth = 2f
                c.drawCircle(x, y, b.r, stroke)
                fill.color = Palette.bgDay
                c.drawCircle(x - b.r / 3, y - b.r / 3, b.r / 4, fill)
            }
        } else {
            bath.bubbles.take(8).forEachIndexed { i, b ->
                val x = b.x + (i % 3) * 6 - 6
                val y = b.y - 18
                fill.color = if (i % 2 == 1) Palette.barWarn else Palette.white
                c.drawRect(x - 6, y - 2, x + 7, y + 2, fill)
                c.drawRect(x - 2, y - 6, x + 2, y + 7, fill)
            }
        }
    }

    private fun drawThumb(c: Canvas, sprite: Tpk2Sprite?, left: Float, top: Float, side: Float) {
        val a = sprite?.actions?.get(Act.idle) ?: return
        val bitmap = bitmapOf(sprite, Act.idle, 0) ?: return
        val scale = side / maxOf(a.w, a.h)
        val l = left + (side - a.w * scale) / 2
        val t = top + (side - a.h * scale) / 2
        box.set(l, t, l + a.w * scale, t + a.h * scale)
        c.drawBitmap(bitmap, null, box, pixels)
    }

    internal fun bitmapOf(sprite: Tpk2Sprite, act: Int, frame: Int): Bitmap? {
        val key = FrameKey(sprite, act, frame)
        frames[key]?.let { return it }
        val a = sprite.actions[act] ?: return null
        val argb = Tpk2.frameArgb(sprite, act, frame) ?: return null
        return Bitmap.createBitmap(argb, a.w, a.h, Bitmap.Config.ARGB_8888).also { frames[key] = it }
    }

    internal fun drawIcon(c: Canvas, icon: PixelIcon, left: Float, top: Float, scale: Float) {
        val bitmap = icons.getOrPut(icon) {
            Bitmap.createBitmap(icon.argb, icon.w, icon.h, Bitmap.Config.ARGB_8888)
        }
        box.set(left, top, left + icon.w * scale, top + icon.h * scale)
        c.drawBitmap(bitmap, null, box, pixels)
    }

    private fun drawEgg(c: Canvas, cracks: Int) {
        val cy = TP.petCY
        box.set(TP.cx - 60f, cy - 75f, TP.cx + 60f, cy + 75f)
        fill.color = 0xFFF6F0DC.toInt()
        c.drawOval(box, fill)
        stroke.color = Palette.ink
        stroke.strokeWidth = 3f
        c.drawOval(box, stroke)
        fill.color = 0xFFD8C9A4.toInt()
        c.drawCircle(TP.cx - 22f, cy - 10f, 9f, fill)
        c.drawCircle(TP.cx + 14f, cy + 8f, 9f, fill)
        c.drawCircle(TP.cx - 6f, cy + 34f, 9f, fill)
        fun crack(x: Float, y: Float, dx: Float) {
            c.drawLine(x, y, x + dx, y + 12f, stroke)
            c.drawLine(x + dx, y + 12f, x, y + 24f, stroke)
            c.drawLine(x, y + 24f, x + dx, y + 36f, stroke)
        }
        if (cracks >= 1) crack(TP.cx + 6f, cy - 46f, 10f)
        if (cracks >= 2) crack(TP.cx - 18f, cy + 4f, -12f)
    }

    private fun panel(c: Canvas, night: Boolean) {
        fill.color = if (night) Palette.bgNight else Palette.bgDay
        c.drawRect(0f, TP.panelTop, TP.screen, TP.screen, fill)
    }

    private fun drawBar(c: Canvas, slot: TextSlot, index: Int, value: Int, night: Boolean) {
        write(c, slot, Core.tp_bar_label(index), night, centred = false)
        val left = slot.left + slot.maxWidth + 4f
        val top = slot.cy - TP.barHeight / 2
        roundRect(c, left, top, TP.barWidth, TP.barHeight, 5f, Palette.track)
        val width = (TP.barWidth - 4f) * value.coerceIn(0, 100) / 100f
        if (width > 0f) {
            val color = if (value >= 50) Palette.barOk else if (value >= 25) Palette.barWarn else Palette.barBad
            roundRect(c, left + 2f, top + 2f, width, TP.barHeight - 4f, 4f, color)
        }
    }

    private fun drawFeedMenu(c: Canvas, focus: Int) {
        val width = 4 * TP.foodColumn
        roundRect(c, TP.foodLeft, TP.foodTop, width, TP.foodHeight, 14f, Palette.white)
        outline(c, TP.foodLeft, TP.foodTop, width, TP.foodHeight, 14f, Palette.ink, 2f)
        (Icons.berries + Icons.candy).forEachIndexed { i, icon ->
            drawIcon(c, icon, TP.foodLeft + 9f + i * TP.foodColumn, TP.foodTop + 8f, 3f)
        }
        outline(
            c, TP.foodLeft + focus * TP.foodColumn + 3f, TP.foodTop + 3f,
            TP.foodColumn - 6f, TP.foodHeight - 6f, 10f, Palette.ink, 5f,
        )
    }

    /** One line in [slot], shrunk or cut to fit. [plate] puts the role's
     *  background behind it, for text over the painted scene. */
    internal fun write(
        c: Canvas,
        slot: TextSlot,
        value: String,
        night: Boolean = false,
        centred: Boolean = true,
        plate: Boolean = false,
        color: Int? = null,
    ) {
        val (shown, size) = Layout.fitText(value, Layout.textSize(slot.role), slot.maxWidth) { s, px ->
            text.textSize = px
            text.measureText(s)
        }
        text.textSize = size
        text.textAlign = if (centred) Paint.Align.CENTER else Paint.Align.LEFT
        val x = if (centred) slot.left + slot.maxWidth / 2 else slot.left
        if (plate && shown.isNotEmpty()) {
            val width = text.measureText(shown) + 20f
            val left = if (centred) x - width / 2 else x - 10f
            roundRect(
                c, left, slot.cy - size / 2 - 4f, width, size + 8f, 10f,
                Palette.background(slot.role, night),
            )
        }
        text.color = color ?: Palette.text(slot.role, night)
        c.drawText(shown, x, slot.cy - (text.ascent() + text.descent()) / 2, text)
    }

    internal fun roundRect(c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, color: Int) {
        fill.color = color
        box.set(x, y, x + w, y + h)
        c.drawRoundRect(box, r, r, fill)
    }

    internal fun outline(
        c: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, color: Int, width: Float,
    ) {
        stroke.color = color
        stroke.strokeWidth = width
        box.set(x, y, x + w, y + h)
        c.drawRoundRect(box, r, r, stroke)
    }

    private fun iconOf(action: Action) = when (action) {
        Action.Feed -> Icons.food
        Action.Play -> Icons.play
        Action.Light -> Icons.light
        Action.Clean -> Icons.clean
    }

    private val starterSlots = listOf(TextSlot.Starter0, TextSlot.Starter1, TextSlot.Starter2)
}
