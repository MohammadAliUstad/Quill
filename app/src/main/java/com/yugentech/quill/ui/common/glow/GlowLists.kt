package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.theme.layout.isLandscape

/** Further than any screen's glow reaches. */
private const val PAST_THE_GLOW = 4000f

/** [glowSides] for a main tab: one column, or two panes in landscape. */
@Composable
fun glowTabSides(width: Dp, contentPadding: PaddingValues): GlowSides = glowSides(
    width = width,
    max = glowPageMaxWidth(isLandscape()),
    padding = contentPadding
)

/**
 * How far the list, one without gaps between its items, has moved up, for the glow behind it. A list
 * only knows the sizes of the items on screen, so the ones that have gone off the top are remembered;
 * past any it never showed, it counts as past the glow.
 */
@Composable
fun rememberScrolledFromTop(listState: LazyListState): () -> Float = remember(listState) {
    val sizes = mutableMapOf<Int, Int>()
    val scrolled = {
        val visible = listState.layoutInfo.visibleItemsInfo
        visible.forEach { sizes[it.index] = it.size }
        val first = visible.firstOrNull()
        if (first == null) {
            0f
        } else {
            var above = 0f
            var index = 0
            while (index < first.index && above < PAST_THE_GLOW) {
                above += sizes[index]?.toFloat() ?: PAST_THE_GLOW
                index++
            }
            above - first.offset
        }
    }
    scrolled
}

/** Two lists side by side, for landscape. Each scrolls by itself, right out to the screen's edge. */
@Composable
fun GlowTwoLists(
    startState: LazyListState,
    endState: LazyListState,
    sides: GlowSides,
    top: Dp,
    bottom: Dp,
    modifier: Modifier = Modifier,
    start: LazyListScope.() -> Unit,
    end: LazyListScope.() -> Unit
) {
    Row(modifier.fillMaxSize()) {
        LazyColumn(
            state = startState,
            contentPadding = PaddingValues(start = sides.start, top = top + 8.dp, bottom = bottom),
            modifier = Modifier.width(sides.start + sides.pane).fillMaxHeight(),
            content = start
        )
        LazyColumn(
            state = endState,
            contentPadding = PaddingValues(end = sides.end, top = top, bottom = bottom),
            modifier = Modifier.weight(1f).fillMaxHeight(),
            content = end
        )
    }
}
