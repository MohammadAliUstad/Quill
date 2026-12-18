package com.yugentech.theme.layout

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * A large, collapsing top bar, and a regular one-line bar on a short window (a phone on its side),
 * where the large bar's expanded height would take close to half of what little height there is.
 *
 * Takes the same [scrollBehavior] either way. The regular bar stays put, only changing colour once
 * the content scrolls under it, as the large one does when collapsed.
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
    if (!isCompactHeight()) {
        LargeTopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            windowInsets = topBarInsets(),
            colors = colors,
            scrollBehavior = scrollBehavior
        )
        return
    }

    // Handed to the regular bar, an "exit until collapsed" behaviour would scroll it off the
    // screen. Left alone, it would go on holding back the first part of every scroll to collapse
    // a large bar that isn't there. So it's told there's nothing to collapse.
    if (scrollBehavior != null) {
        SideEffect {
            scrollBehavior.state.heightOffsetLimit = 0f
            scrollBehavior.state.heightOffset = 0f
        }
    }
    val isScrolled by remember(scrollBehavior) {
        derivedStateOf { (scrollBehavior?.state?.contentOffset ?: 0f) < -1f }
    }
    val container by animateColorAsState(
        targetValue = if (isScrolled) colors.scrolledContainerColor else colors.containerColor,
        label = "topBarContainer"
    )
    TopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = topBarInsets(),
        colors = colors.copy(containerColor = container, scrolledContainerColor = container)
    )
}
