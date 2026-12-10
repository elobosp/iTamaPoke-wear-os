// The game screen: runs the core's clock and turns touch and bezel into
// commands. What it looks like is PetRenderer's job.
package com.itamapoke.wear.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalView
import com.itamapoke.wear.assets.MonsDir
import com.itamapoke.wear.audio.CryPlayer
import com.itamapoke.wear.battle.BattleStep
import com.itamapoke.wear.battle.Encounter
import com.itamapoke.wear.battle.NativeBattle
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.dex.Pokedex
import com.itamapoke.wear.game.Game
import com.itamapoke.wear.games.Arcade
import com.itamapoke.wear.games.GameKind
import com.itamapoke.wear.games.Outcome
import java.util.Calendar
import kotlin.random.Random
import kotlinx.coroutines.withTimeoutOrNull

private const val FRAME_MS = 50L      // sprite frames are 50 ms or longer
private const val MENU_MS = 6_000L
private const val SWIPE_UNITS = 80f
private const val RELEASE_MS = 10_000L  // an unanswered release question closes
private const val HOLD_MS = 3_000L
private const val DENY = 7

@Composable
fun PetScene(game: Game, mons: MonsDir, focus: FocusRing, sfx: (Int) -> Unit, cry: CryPlayer) {
    val renderer = remember(mons) { PetRenderer(mons) }
    val foodFocus = remember { FocusRing(4, focus.stepPx) }
    val starters = remember {
        StarterCursor(FocusRing(Core.tp_starter_count(), focus.stepPx))
    }
    var frameMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var menuUntil by remember { mutableLongStateOf(0L) }
    val requester = remember { FocusRequester() }
    val clicks = remember { ButtonClicks() }
    val behaviour = remember { Behaviour { Random.nextInt(it) } }
    val bath = remember { Bath { Random.nextInt(it) } }
    val dialogFocus = remember { FocusRing(2, focus.stepPx) }
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    var releaseUntil by remember { mutableLongStateOf(0L) }
    var cta by remember { mutableStateOf<Cta?>(null) }
    val arcade = remember {
        Arcade(
            random = Random.Default,
            effectPct = Core::tp_type_effect_pct,
            report = { kind, score -> reportGame(kind, score).also { game.saveNow(SystemClock.elapsedRealtime()) } },
            stepPx = focus.stepPx,
        )
    }
    val view = LocalView.current
    val pokedex = remember {
        Pokedex(
            Core.tp_dex_count(),
            raised = { Core.tp_dex_registered(it) != 0 },
            caught = { Core.tp_dex_caught(it) != 0 },
            stepPx = focus.stepPx,
        )
    }
    val encounter = remember { Encounter(NativeBattle, focus.stepPx) }

    /** An animation owns the screen and nothing can be pressed. */
    fun busy() = Core.tp_ceremony() != 0 || Core.tp_evolving_now() != 0

    fun currentCta(): Cta? =
        if (Core.tp_awaiting_starter() != 0 || Core.tp_is_egg() != 0 || busy()) {
            null
        } else {
            ctaFor(
                Core.tp_wants_evolve() != 0,
                Core.tp_can_runaway() != 0,
                Core.tp_wants_farewell() != 0,
            )
        }

    /** The ring's last slot is the creature's name. */
    fun onName() = focus.index == focus.count - 1

    fun playCry(dex: Int) {
        mons.cry(dex)?.let { cry.toggle(dex, it) }
    }

    fun decide(accept: Boolean) {
        val asked = dialog ?: return
        dialog = null
        val now = SystemClock.elapsedRealtime()
        game.act(now, awayFirst = asked.startsCeremony(accept)) {
            when (asked) {
                Dialog.Evolve -> when {
                    !accept -> Core.tp_decline_evolve()
                    Core.tp_can_evolve_now() != 0 -> Core.tp_evolve()
                    else -> sfx(DENY)
                }
                Dialog.Farewell ->
                    if (accept) Core.tp_start_farewell() else Core.tp_decline_farewell()
                Dialog.Release -> if (accept) Core.tp_release()
                Dialog.Runaway -> if (accept) Core.tp_start_runaway()
            }
        }
        game.saveNow(now)
    }

    fun run(command: Command) {
        soundFor(command, Core.tp_sleeping() != 0)?.let(sfx)
        when (command) {
            Command.None -> return
            Command.NextLanguage -> Core.tp_set_language((Core.tp_language() + 1) % LANGUAGE_CODES.size)
            is Command.ChooseStarter -> {
                Core.tp_choose_starter(Core.tp_starter_dex(command.slot))
                game.saveNow(SystemClock.elapsedRealtime())  // once only: do not wait for the autosave
            }
            Command.TapEgg -> {
                Core.tp_egg_tap()
                game.saveNow(SystemClock.elapsedRealtime())
            }
            Command.OpenFeed -> {
                foodFocus.reset()
                menuUntil = frameMs + MENU_MS
            }
            Command.CloseMenu -> {
                menuUntil = 0
                dialog = null
            }
            is Command.Ask -> {
                menuUntil = 0
                dialogFocus.reset()
                if (command.dialog.safeRow == 1) dialogFocus.onRotary(dialogFocus.stepPx)
                releaseUntil = SystemClock.elapsedRealtime() + RELEASE_MS
                dialog = command.dialog
            }
            Command.OpenGames -> arcade.openMenu()
            Command.OpenDex -> {
                menuUntil = 0
                pokedex.open()
            }
            Command.PressBattle -> encounter.press(SystemClock.elapsedRealtime())
            Command.PressGame -> arcade.press(SystemClock.elapsedRealtime())?.let(sfx)
            Command.PressDex -> if (pokedex.isOpen) pokedex.press()?.let { playCry(it) }
            Command.Accept -> decide(true)
            Command.Decline -> decide(false)
            is Command.FeedBerry -> {
                Core.tp_feed_berry(command.color)
                menuUntil = 0
            }
            Command.FeedCandy -> {
                Core.tp_feed_candy()
                menuUntil = 0
            }
            Command.ToggleLight -> Core.tp_toggle_light()
            // The wash itself happens when the suds are gone.
            Command.Clean -> if (Core.tp_is_egg() == 0 && Core.tp_sleeping() == 0) {
                bath.start(SystemClock.elapsedRealtime(), behaviour.pose.x)
            }
            Command.Caress -> Core.tp_caress()
        }
    }

    LaunchedEffect(game) {
        while (true) {
            withFrameMillis { }
            val now = SystemClock.elapsedRealtime()
            // The games move every refresh; the pet is calmer.
            if (now - frameMs >= if (arcade.game != null) 0L else FRAME_MS) {
                // The pet's clock stops while the player decides its fate.
                game.frame(now, frozen = dialog == Dialog.Evolve || dialog == Dialog.Farewell)
                if (dialog == Dialog.Release && now > releaseUntil) dialog = null
                if (Core.tp_awaiting_starter() == 0 && busy()) {
                    menuUntil = 0
                    dialog = null
                }
                arcade.tick(now, now - frameMs)?.let(sfx)
                cta = currentCta()
                // A wild creature only turns up on an idle pet that could fight.
                val ready = !arcade.open && !pokedex.isOpen && dialog == null && cta == null && !busy() &&
                    now >= menuUntil && Core.tp_awaiting_starter() == 0 &&
                    Core.tp_is_egg() == 0 && Core.tp_sleeping() == 0
                Core.tp_battle_check_wild(if (ready) 1 else 0)
                val before = encounter.step
                encounter.sync(now)
                // A battle's result changes the pet: do not wait for the autosave.
                if (encounter.step != before &&
                    (encounter.step == BattleStep.Catch || encounter.step == BattleStep.Result)
                ) {
                    game.saveNow(now)
                }
                // Watching a sequence or a clock must not dim the screen.
                view.keepScreenOn = arcade.awake(now) || encounter.awake(now)
                focus.resize(Action.values().size + (if (cta != null) 1 else 0) + 1)
                if (Core.tp_awaiting_starter() == 0 && Core.tp_is_egg() == 0) {
                    val sprite = renderer.petSprite()
                    behaviour.advance(now, sprite, Core.tp_mood())
                    if (bath.finished(now)) {
                        Core.tp_clean()
                        behaviour.celebrate(now, sprite)
                    }
                }
                frameMs = now
                clicks.due(now)?.let {
                    when {
                        it != Command.CloseMenu -> run(it)
                        arcade.open -> arcade.back()
                        encounter.fighting -> encounter.back()
                        else -> run(it)
                    }
                }
            }
        }
    }
    // The bezel only reports to a focused node.
    LaunchedEffect(Unit) { requester.requestFocus() }

    // The watch only hands apps its lower button (Back), and the bezel has
    // no click: the button confirms, twice in a menu goes back. Leaving is
    // the upper (Home) button.
    BackHandler {
        val starting = Core.tp_awaiting_starter() != 0
        if (!starting && busy()) return@BackHandler
        if (pokedex.isOpen) {
            // One press chooses, two go back, so the first one waits.
            clicks.press(SystemClock.elapsedRealtime(), true, Command.PressDex)?.let {
                cry.stop()
                pokedex.back()
            }
            return@BackHandler
        }
        if (!starting && !arcade.open) {
            val now = SystemClock.elapsedRealtime()
            encounter.sync(now)
            if (encounter.nested) {
                // In the attack menu two presses go back.
                if (!encounter.settling(now)) {
                    clicks.press(now, true, Command.PressBattle)?.let { encounter.back() }
                }
                return@BackHandler
            }
            if (encounter.press(now)) {
                clicks.cancel()
                return@BackHandler
            }
        }
        if (arcade.open) {
            // In a menu or a touch game the button has nothing to do but go
            // back on a double press; in the others it is the game's button.
            val now = SystemClock.elapsedRealtime()
            if (!arcade.nested) {
                arcade.press(now)?.let(sfx)
                clicks.cancel()
                return@BackHandler
            }
            // On the result card one press closes it; two go back to the menu.
            val confirm =
                if (arcade.game?.over == false) Command.None else Command.PressGame
            clicks.press(now, true, confirm)?.let { arcade.back() }
            return@BackHandler
        }
        val confirm = when {
            starting -> starters.selected?.let { Command.ChooseStarter(it) } ?: Command.None
            dialog != null -> Taps.confirmDialog(dialogFocus.index, dialog!!)
            else -> Taps.confirm(
                isEgg = Core.tp_is_egg() != 0,
                sleeping = Core.tp_sleeping() != 0,
                feedOpen = frameMs < menuUntil,
                focused = Action.values().getOrNull(focus.index),
                focusedFood = foodFocus.index,
                cta = cta,
                menuFocused = onName(),
            )
        }
        val now = SystemClock.elapsedRealtime()
        val feeding = frameMs < menuUntil
        if (feeding) menuUntil = frameMs + MENU_MS  // still choosing
        clicks.press(now, feeding || dialog != null, confirm)?.let { run(it) }
    }

    fun tapCommand(x: Float, y: Float): Command {
        if (Core.tp_awaiting_starter() != 0) {
            return Taps.starter(x, y, starters.page, Core.tp_starter_count())
        }
        if (busy()) return Command.None
        dialog?.let { return Taps.dialog(x, y, it) }
        return Taps.idle(
            x, y,
            isEgg = Core.tp_is_egg() != 0,
            sleeping = Core.tp_sleeping() != 0,
            feedOpen = frameMs < menuUntil,
            cta = cta,
        )
    }

    Box(Modifier.fillMaxSize()) {
    Canvas(
        Modifier
            .fillMaxSize()
            .onRotaryScrollEvent {
                val delta = it.verticalScrollPixels
                clicks.cancel()
                when {
                    Core.tp_awaiting_starter() != 0 -> starters.rotate(delta)
                    pokedex.isOpen -> {
                        cry.stop()
                        pokedex.rotate(delta)
                    }
                    arcade.open -> arcade.rotate(delta)
                    encounter.step != null -> encounter.rotate(delta)
                    dialog != null -> dialogFocus.onRotary(delta)
                    frameMs < menuUntil -> {
                        foodFocus.onRotary(delta)
                        menuUntil = frameMs + MENU_MS  // still choosing
                    }
                    else -> focus.onRotary(delta)
                }
                true
            }
            .focusRequester(requester)
            .focusable()
            .pointerInput(game) {
                var held = false
                fun units(at: Offset): Offset {
                    val unit = minOf(size.width, size.height) / TP.screen
                    return Offset(at.x / unit, at.y / unit)
                }
                detectTapGestures(
                    // Holding on the pet for three seconds asks to let it go.
                    onPress = { at ->
                        held = false
                        val p = units(at)
                        if (Core.tp_awaiting_starter() == 0 && !arcade.open && !pokedex.isOpen &&
                            encounter.step == null &&
                            tapCommand(p.x, p.y) == Command.Caress &&
                            withTimeoutOrNull(HOLD_MS) { tryAwaitRelease() } == null
                        ) {
                            held = true
                            run(Command.Ask(Dialog.Release))
                        }
                    },
                    onTap = { at ->
                        if (!held) {
                            clicks.cancel()
                            val p = units(at)
                            val now = SystemClock.elapsedRealtime()
                            val shown = pokedex.detail
                            if (shown != null) {
                                when {
                                    DexLayout.onBack(p.y) -> {
                                        cry.stop()
                                        pokedex.back()
                                    }
                                    DexLayout.onDots(p.y) -> {
                                        cry.stop()
                                        pokedex.showPage(if (p.x < TP.cx) 0 else 1)
                                    }
                                    pokedex.page == 0 && pokedex.known(shown) &&
                                        DexLayout.onCry(p.x, p.y) -> playCry(shown)
                                }
                            } else if (arcade.open) {
                                arcade.tap(p.x, p.y, now)?.let(sfx)
                            } else if (Core.tp_awaiting_starter() != 0 ||
                                !encounter.tap(p.x, p.y, now)
                            ) {
                                run(tapCommand(p.x, p.y))
                            }
                        }
                    },
                )
            }
            .pointerInput(game) {
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        val units = dragged / (size.width / TP.screen)
                        if (kotlin.math.abs(units) <= SWIPE_UNITS) return@detectHorizontalDragGestures
                        val step = if (units < 0) 1 else -1
                        if (Core.tp_awaiting_starter() != 0) {
                            starters.showPage(
                                Taps.page(starters.page, step, Core.tp_starter_count()),
                            )
                        } else if (pokedex.detail != null) {
                            cry.stop()
                            pokedex.showPage(pokedex.page + step)
                        } else if (!arcade.open && !pokedex.isOpen && encounter.step == null &&
                            dialog == null && !busy() && Core.tp_is_egg() == 0 &&
                            frameMs >= menuUntil
                        ) {
                            run(Command.OpenDex)  // the web build's sideways swipe
                        }
                    },
                ) { _, amount -> dragged += amount }
            }
            // A running game answers the finger landing, not leaving. Last in
            // the chain, so it sees the touch first and keeps it.
            .pointerInput(game) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (arcade.game?.over != false) return@awaitEachGesture
                    down.consume()
                    clicks.cancel()
                    val unit = minOf(size.width, size.height) / TP.screen
                    arcade.tap(
                        down.position.x / unit, down.position.y / unit,
                        SystemClock.elapsedRealtime(),
                    )?.let(sfx)
                }
            },
    ) {
        // Reading frameMs here is what makes each tick repaint.
        val now = frameMs
        val ui = SceneUi(
            focus.index, now < menuUntil, foodFocus.index, starters.page, starters.selected,
            behaviour.pose, bath, cta, dialog, dialogFocus.index, arcade.takeIf { it.open },
            encounter, pokedex.detail, pokedex.page,
            pokedex.detail?.let { cry.progress(it) }, onName(),
        )
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            val saved = canvas.save()
            val unit = size.minDimension / TP.screen
            canvas.scale(unit, unit)
            renderer.draw(canvas, now, hour, ui)
            canvas.restoreToCount(saved)
        }
    }
    // Over the canvas, which keeps the bezel's focus.
    if (pokedex.isOpen && pokedex.detail == null) DexList(pokedex, mons)
    }
}

/** Hands a finished game to the core, which turns it into joy or training. */
private fun reportGame(kind: GameKind, score: Int): Outcome = when (kind) {
    GameKind.Ball -> Outcome(Core.tp_play_result(score) != 0)
    GameKind.Catch -> Outcome(Core.tp_catch_result(score) != 0)
    GameKind.Memo -> (Core.tp_memo_result(score) != 0).let { Outcome(it, Core.tp_last_gain()) }
    GameKind.Clean -> (Core.tp_clean_result(score) != 0).let { Outcome(it, Core.tp_last_gain()) }
    GameKind.Type -> (Core.tp_type_result(score) != 0).let { Outcome(it, Core.tp_last_gain()) }
}
