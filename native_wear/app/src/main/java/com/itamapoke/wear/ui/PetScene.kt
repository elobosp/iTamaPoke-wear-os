// The game screen: runs the core's clock and turns touch and bezel into
// commands. What it looks like is PetRenderer's job.
package com.itamapoke.wear.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import com.itamapoke.wear.assets.MonsDir
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.game.Game
import java.util.Calendar

private const val FRAME_MS = 50L      // sprite frames are 50 ms or longer
private const val MENU_MS = 6_000L
private const val SWIPE_UNITS = 80f

@Composable
fun PetScene(game: Game, mons: MonsDir, focus: FocusRing) {
    val renderer = remember(mons) { PetRenderer(mons) }
    val cursor = remember(focus) { BezelCursor(focus) }
    val foodCursor = remember { BezelCursor(FocusRing(4, focus.stepPx)) }
    val pageTurner = remember { FocusRing(3, focus.stepPx) }
    var frameMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var menuUntil by remember { mutableLongStateOf(0L) }
    var page by remember { mutableIntStateOf(0) }
    val requester = remember { FocusRequester() }

    LaunchedEffect(game) {
        while (true) {
            withFrameMillis { }
            val now = SystemClock.elapsedRealtime()
            if (now - frameMs >= FRAME_MS) {
                game.frame(now)
                frameMs = now
            }
        }
    }
    // Back goes up one level: out of the food menu before out of the app.
    val menuOpen by remember { derivedStateOf { frameMs < menuUntil } }
    BackHandler(enabled = menuOpen) { menuUntil = 0 }

    // The bezel only reports to a focused node.
    LaunchedEffect(Unit) { requester.requestFocus() }

    fun run(command: Command) {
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
                foodCursor.ring.reset()
                foodCursor.hide()
                // Opened with the bezel: keep going with the bezel.
                if (cursor.focused(frameMs) == Action.Feed.ordinal) foodCursor.show(frameMs)
                menuUntil = frameMs + MENU_MS
            }
            Command.CloseMenu -> menuUntil = 0
            is Command.FeedBerry -> {
                Core.tp_feed_berry(command.color)
                menuUntil = 0
            }
            Command.FeedCandy -> {
                Core.tp_feed_candy()
                menuUntil = 0
            }
            Command.ToggleLight -> Core.tp_toggle_light()
            Command.Clean -> Core.tp_clean()
            Command.Caress -> Core.tp_caress()
        }
    }

    fun turnPage(delta: Int) {
        page = Taps.page(page, delta, Core.tp_starter_count())
    }

    Canvas(
        Modifier
            .fillMaxSize()
            .onRotaryScrollEvent {
                val delta = it.verticalScrollPixels
                when {
                    Core.tp_awaiting_starter() != 0 -> turnPage(pageTurner.onRotary(delta))
                    frameMs < menuUntil -> {
                        foodCursor.rotate(delta, frameMs)
                        menuUntil = frameMs + MENU_MS  // still choosing
                    }
                    else -> cursor.rotate(delta, frameMs)
                }
                true
            }
            .focusRequester(requester)
            .focusable()
            .pointerInput(game) {
                detectTapGestures { at ->
                    val unit = minOf(size.width, size.height) / TP.screen
                    val x = at.x / unit
                    val y = at.y / unit
                    run(
                        if (Core.tp_awaiting_starter() != 0) {
                            Taps.starter(x, y, page, Core.tp_starter_count())
                        } else {
                            Taps.idle(
                                x, y,
                                isEgg = Core.tp_is_egg() != 0,
                                sleeping = Core.tp_sleeping() != 0,
                                feedOpen = frameMs < menuUntil,
                                focused = cursor.focused(frameMs)?.let { Action.values()[it] },
                                focusedFood = foodCursor.focused(frameMs),
                            )
                        },
                    )
                }
            }
            .pointerInput(game) {
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        val units = dragged / (size.width / TP.screen)
                        if (Core.tp_awaiting_starter() != 0 && kotlin.math.abs(units) > SWIPE_UNITS) {
                            turnPage(if (units < 0) 1 else -1)
                        }
                    },
                ) { _, amount -> dragged += amount }
            },
    ) {
        // Reading frameMs here is what makes each tick repaint.
        val now = frameMs
        val ui = SceneUi(cursor.focused(now), now < menuUntil, foodCursor.focused(now), page)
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
}
