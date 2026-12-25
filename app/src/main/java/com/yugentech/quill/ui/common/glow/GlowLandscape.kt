package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** Two panes side by side, on a tablet, get no wider than this together. */
val GlowTwoPaneMaxWidth: Dp = 1040.dp

/** How wide a page's content goes: one column upright, two side by side in landscape. */
internal fun glowPageMaxWidth(landscape: Boolean): Dp = if (landscape) GlowTwoPaneMaxWidth else GlowMaxWidth

/** The camera cutout and the system's buttons, where they're at the sides of the screen. */
val sideInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)

/** The space either side of a screen's content, and the width of each of its two panes. */
@Immutable
class GlowSides(val start: Dp, val end: Dp, val pane: Dp)

/** Centres content up to [max] wide in a screen [width] wide, clear of [padding]'s sides. */
@Composable
fun glowSides(
    width: Dp,
    max: Dp = GlowMaxWidth,
    padding: PaddingValues = sideInsets.asPaddingValues()
): GlowSides {
    val direction = LocalLayoutDirection.current
    val start = padding.calculateStartPadding(direction)
    val end = padding.calculateEndPadding(direction)
    val room = (width - start - end).coerceAtLeast(0.dp)
    val spare = ((room - max) / 2).coerceAtLeast(0.dp)
    return GlowSides(start = start + spare, end = end + spare, pane = (room - spare * 2) / 2)
}

/** Fades what runs off a pane's left and right edges, such as the onboarding's line, instead of cutting it. */
fun Modifier.fadedSides(width: Dp = 18.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val edge = if (size.width > 0f) (width.toPx() / size.width).coerceIn(0f, 0.5f) else 0f
        val fade = Brush.horizontalGradient(
            0f to Color.Transparent,
            edge to Color.Black,
            1f - edge to Color.Black,
            1f to Color.Transparent
        )
        onDrawWithContent {
            drawContent()
            drawRect(fade, blendMode = BlendMode.DstIn)
        }
    }
