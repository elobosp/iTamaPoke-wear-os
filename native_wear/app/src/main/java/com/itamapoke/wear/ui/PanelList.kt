// A list screen: title on top, rows under it. The bezel moves the selection
// and the list follows; a finger can scroll and tap.
package com.itamapoke.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.itamapoke.wear.panel.PanelContent
import com.itamapoke.wear.panel.Panels

private const val ROW = 76f
private const val GAP = 8f
private const val HEADER = 82f

@Composable
fun PanelList(panels: Panels, content: PanelContent, onTap: (Int) -> Unit) {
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
                ?.let { panels.select(it.index) }
        }
    }
    LaunchedEffect(panels.selected, panels.screen) {
        if (touched && state.isScrollInProgress) return@LaunchedEffect
        touched = false
        state.scrollToItem(panels.selected)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(Palette.bgDay))) {
        val density = LocalDensity.current
        val unit = minOf(constraints.maxWidth, constraints.maxHeight) / TP.screen
        fun dp(units: Float) = with(density) { (units * unit).toDp() }
        fun style(units: Float, color: Int) = TextStyle(
            color = Color(color),
            fontSize = with(density) { (units * unit).toSp() },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        val shape = RoundedCornerShape(dp(18f))

        LazyColumn(
            Modifier.fillMaxSize(),
            state = state,
            // The selected row sits in the middle, where the screen is widest.
            contentPadding = PaddingValues(vertical = dp((TP.screen - ROW) / 2)),
            verticalArrangement = Arrangement.spacedBy(dp(GAP)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(content.rows.size) { index ->
                val row = content.rows[index]
                val selected = index == panels.selected
                val ink = row.tone?.text ?: Palette.ink
                val fill = row.tone?.fill ?: if (row.act != null) Palette.white else Palette.bgDay
                val edge = when {
                    selected -> 6f
                    row.act != null -> 1.5f
                    else -> 0f
                }
                var box = Modifier
                    .width(dp(340f))
                    .heightIn(min = dp(ROW))
                    .background(Color(fill), shape)
                if (edge > 0f) box = box.border(dp(edge), Color(Palette.ink), shape)
                Box(
                    box.clickable { onTap(index) }.padding(horizontal = dp(14f), vertical = dp(8f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(
                            row.title,
                            style = style(26f, ink),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (row.detail.isNotEmpty()) {
                            BasicText(
                                row.detail,
                                style = style(22f, ink),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        row.bar?.let { bar ->
                            Box(
                                Modifier
                                    .padding(top = dp(6f))
                                    .width(dp(220f))
                                    .height(dp(12f))
                                    .background(Color(Palette.track), shape),
                            ) {
                                Box(
                                    Modifier
                                        .width(dp(220f * bar))
                                        .height(dp(12f))
                                        .background(Color(Palette.barOk), shape),
                                )
                            }
                        }
                    }
                }
            }
        }
        // Rows scroll away under the title.
        Box(
            Modifier
                .fillMaxWidth()
                .height(dp(HEADER))
                .background(Color(Palette.bgDay))
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.BottomCenter,
        ) {
            BasicText(
                content.title,
                Modifier.width(dp(290f)).padding(bottom = dp(10f)),
                style = style(28f, Palette.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
