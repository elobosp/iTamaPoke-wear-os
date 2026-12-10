// The Pokedex list. Compose, for finger scrolling; the bezel moves the
// selection and the list follows it.
package com.itamapoke.wear.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.itamapoke.wear.assets.MonsDir
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.dex.DexFilter
import com.itamapoke.wear.dex.Pokedex

private val RAISED = Color(0xFFBFE8C8)
private val CAUGHT = Color(0xFFF5DCA0)
private val UNKNOWN = Color(0xFFDFE3EA)

private const val ROW = 76f
private const val GAP = 8f

@Composable
fun DexList(dex: Pokedex, mons: MonsDir) {
    val state = rememberLazyListState()
    val dragged by state.interactionSource.collectIsDraggedAsState()
    // Set by a finger; the selection then follows the list, not the reverse.
    var touched by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) { if (dragged) touched = true }
    LaunchedEffect(state.isScrollInProgress) {
        if (touched && !state.isScrollInProgress) {
            val info = state.layoutInfo
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo
                .minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - middle) }
                ?.let { dex.select(it.index) }
        }
    }
    LaunchedEffect(dex.selected, dex.filter) {
        if (touched && state.isScrollInProgress) return@LaunchedEffect
        touched = false
        state.scrollToItem(dex.selected)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(Palette.bgDay))) {
        val density = LocalDensity.current
        val unit = minOf(constraints.maxWidth, constraints.maxHeight) / TP.screen
        fun dp(units: Float) = with(density) { (units * unit).toDp() }
        fun style(units: Float) = TextStyle(
            color = Color(Palette.ink),
            fontSize = with(density) { (units * unit).toSp() },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        val shape = RoundedCornerShape(dp(18f))

        @Composable
        fun item(slot: Int, color: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
            val selected = slot == dex.selected
            Box(
                Modifier
                    .width(dp(340f))
                    .height(dp(ROW))
                    .background(color, shape)
                    .border(dp(if (selected) 6f else 1.5f), Color(Palette.ink), shape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) { content() }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            state = state,
            // The selected row sits in the middle, where the screen is widest.
            contentPadding = PaddingValues(vertical = dp((TP.screen - ROW) / 2)),
            verticalArrangement = Arrangement.spacedBy(dp(GAP)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                item(0, Color(Palette.white), onClick = { dex.nextFilter() }) {
                    val label = when (dex.filter) {
                        DexFilter.All -> Core.tp_filter_all_text()
                        DexFilter.Raised -> Core.tp_raised_mark_text()
                        DexFilter.Caught -> Core.tp_caught_mark_text()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText("< $label >", style = style(28f), maxLines = 1)
                        BasicText("${dex.entries.size}", style = style(22f))
                    }
                }
            }
            items(dex.entries.size, key = { dex.entries[it] }) { index ->
                val number = dex.entries[index]
                val registered = Core.tp_dex_registered(number) != 0
                val caught = Core.tp_dex_caught(number) != 0
                val known = registered || caught
                val color = if (registered) RAISED else if (caught) CAUGHT else UNKNOWN
                item(index + 1, color, onClick = { dex.select(index + 1); dex.openDetail(number) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val thumb = remember(number, known) {
                            mons.thumbs()?.thumb(number, silhouette = !known)
                                ?.toBitmap()?.asImageBitmap()
                        }
                        Box(Modifier.size(dp(64f)), contentAlignment = Alignment.Center) {
                            if (thumb != null) {
                                Image(
                                    thumb, null, Modifier.fillMaxSize(),
                                    filterQuality = FilterQuality.None,
                                )
                            }
                        }
                        Spacer(Modifier.width(dp(10f)))
                        Column(Modifier.width(dp(236f))) {
                            val shiny = if (Core.tp_dex_shiny(number) != 0) " *" else ""
                            BasicText(
                                if (known) Core.tp_dex_name(number) + shiny else "???",
                                style = style(28f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText("#%03d".format(java.util.Locale.ROOT, number), style = style(22f))
                        }
                    }
                }
            }
        }
    }
}
