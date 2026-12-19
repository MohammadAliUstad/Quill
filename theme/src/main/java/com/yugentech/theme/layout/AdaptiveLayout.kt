package com.yugentech.theme.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

// How every screen adapts to the shape of its window, the same as in Sessions. Here in the theme
// module so the app and the reader share it.

/** The window is wider than it's tall: a phone or tablet on its side. */
@Composable
@ReadOnlyComposable
fun isLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp
}

/** The window is short, like a phone on its side: large headers and pictures need to shrink. */
@Composable
@ReadOnlyComposable
fun isCompactHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480

/** The window has room for two columns side by side: on its side, or a tablet either way up. */
@Composable
@ReadOnlyComposable
fun isTwoPane(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp || configuration.screenWidthDp >= 700
}

/** The widest a single column of rows or text grows before it's centred instead. */
val ReadableContentWidth: Dp = 640.dp

/** The widest two columns side by side grow, together. */
val TwoPaneMaxWidth: Dp = 1000.dp

/** The widest a dialog grows. */
val DialogMaxWidth: Dp = 460.dp

/** A dialog's width: [fraction] of the window, up to [DialogMaxWidth]. */
fun Modifier.dialogWidth(fraction: Float = 0.86f): Modifier =
    // The cap goes first: once fillMaxWidth has set a width, a later one can't shrink it
    widthIn(max = DialogMaxWidth / fraction).fillMaxWidth(fraction)

/** Everything to keep clear of but the keyboard: the system bars and the camera cutout. */
@Composable
fun barsAndCutout(): WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/**
 * A top bar's insets. The default ones leave out the camera cutout, which on its side sits just
 * where the back button is.
 */
@Composable
fun topBarInsets(): WindowInsets =
    barsAndCutout().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/** What the system takes from the sides: the larger of the two, so content stays centred. */
@Composable
fun systemSidePadding(): Dp {
    val sides = barsAndCutout().only(WindowInsetsSides.Horizontal).asPaddingValues()
    val direction = LocalLayoutDirection.current
    return max(sides.calculateStartPadding(direction), sides.calculateEndPadding(direction))
}

/** [minPadding] on each side, clear of the system's: for grids, which use the whole width. */
@Composable
fun safeSidePadding(minPadding: Dp = 16.dp): Dp = minPadding + systemSidePadding()

/**
 * The side padding that keeps a full-width list's content to [maxContentWidth], centred, and never
 * less than [minPadding]. As padding rather than a narrower list, so it still scrolls from anywhere.
 */
@Composable
fun readableSidePadding(minPadding: Dp = 16.dp, maxContentWidth: Dp = ReadableContentWidth): Dp {
    val windowWidth = LocalConfiguration.current.screenWidthDp.dp
    return max(safeSidePadding(minPadding), (windowWidth - maxContentWidth) / 2)
}

/** [height], but never more than the window's own. */
@Composable
@ReadOnlyComposable
fun withinWindowHeight(height: Dp): Dp = height.coerceAtMost(LocalConfiguration.current.screenHeightDp.dp)

/** The same padding with [start], [end], [top] and [bottom] added to it. */
@Composable
fun PaddingValues.expandedBy(
    start: Dp = 0.dp,
    end: Dp = 0.dp,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp
): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction) + start,
        end = calculateEndPadding(direction) + end,
        top = calculateTopPadding() + top,
        bottom = calculateBottomPadding() + bottom
    )
}

/** Just the start and end of this padding. */
@Composable
fun PaddingValues.sides(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(start = calculateStartPadding(direction), end = calculateEndPadding(direction))
}

/** Centres [content], and lets it scroll when the window is too short for it. */
@Composable
fun CenteredScrollBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
