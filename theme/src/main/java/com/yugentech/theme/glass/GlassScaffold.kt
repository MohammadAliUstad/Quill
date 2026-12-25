package com.yugentech.theme.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * A Scaffold whose top bar and floating button can be glass over its content: they find the page
 * in [LocalGlassSource]. For the glass to have something to show, let the content scroll under the
 * top bar (the padding as content padding, not around the list).
 */
@Composable
fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit
) {
    val glass = rememberGlassSource(containerColor)
    Scaffold(
        modifier = modifier,
        topBar = { CompositionLocalProvider(LocalGlassSource provides glass, content = topBar) },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = {
            CompositionLocalProvider(LocalGlassSource provides glass, content = floatingActionButton)
        },
        containerColor = containerColor,
        contentWindowInsets = contentWindowInsets
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().glassSource(glass)) {
            // Glass inside the page can't look through at the page it's in
            CompositionLocalProvider(LocalGlassSource provides null) { content(innerPadding) }
        }
    }
}
