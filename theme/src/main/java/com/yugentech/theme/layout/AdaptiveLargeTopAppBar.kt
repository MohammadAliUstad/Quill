package com.yugentech.theme.layout

import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier

/**
 * A large, collapsing top bar, and a regular one-line bar on a short window (a phone on its side),
 * where the large bar's expanded height would take close to half of what little height there is.
 *
 * Takes the same [scrollBehavior] either way. The bar has no fill of its own: the content scrolls
 * under it, and a scrim in the container colour fades in behind the title and buttons as it does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveLargeTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val clearColors = colors.copy(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent
    )
    val fadeDistance = with(LocalDensity.current) { ScrimFadeDistance.toPx() }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val scrolled = -(scrollBehavior?.state?.contentOffset ?: 0f)
                    alpha = (scrolled / fadeDistance).coerceIn(0f, 1f)
                }
                .background(rememberSmoothScrimBrush(colors.containerColor, topAlpha = 0.95f, solidUntil = 0.55f))
        )

        if (!isCompactHeight()) {
            LargeTopAppBar(
                title = title,
                navigationIcon = navigationIcon,
                actions = actions,
                windowInsets = topBarInsets(),
                colors = clearColors,
                scrollBehavior = scrollBehavior
            )
        } else {
            // Handed to the regular bar, an "exit until collapsed" behaviour would scroll it off
            // the screen. Left alone, it would go on holding back the first part of every scroll to
            // collapse a large bar that isn't there. So it's told there's nothing to collapse.
            if (scrollBehavior != null) {
                SideEffect {
                    scrollBehavior.state.heightOffsetLimit = 0f
                    scrollBehavior.state.heightOffset = 0f
                }
            }
            TopAppBar(
                title = title,
                navigationIcon = navigationIcon,
                actions = actions,
                windowInsets = topBarInsets(),
                colors = clearColors
            )
        }
    }
}

/** How far the content scrolls under the bar before the scrim behind it is all there. */
private val ScrimFadeDistance = 40.dp
