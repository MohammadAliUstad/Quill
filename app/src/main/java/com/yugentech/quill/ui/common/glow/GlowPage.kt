package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.theme.glass.glass
import com.yugentech.theme.glass.glassSource
import com.yugentech.theme.glass.rememberGlassSource

/** The floating back button and the space around it. */
private val BackRowHeight = 76.dp

/**
 * A page opened over the tabs, as About is: [content] scrolling over the glow, beneath a floating
 * back button. [over] is drawn on top of it all, for messages and sheets.
 */
@Composable
fun GlowPage(
    onBack: () -> Unit,
    over: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    GlowTheme {
        val glow = LocalGlow.current
        val scroll = rememberScrollState()
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val glass = rememberGlassSource(glow.page)
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize().background(glow.page)
        ) {
            // Glass can't look through at itself, so the button is beside this, not in it
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().glassSource(glass)
            ) {
                GlowBackdrop(topInset = statusBar, scrolled = { scroll.value.toFloat() }, scene = GlowScene.Dawn)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .padding(top = statusBar + BackRowHeight, bottom = navBar + 8.dp)
                ) {
                    Column(
                        Modifier.windowInsetsPadding(sideInsets).widthIn(max = GlowMaxWidth).fillMaxWidth(),
                        content = content
                    )
                }
            }
            Box(
                Modifier
                    .windowInsetsPadding(sideInsets)
                    .widthIn(max = GlowMaxWidth)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = statusBar + 12.dp)
            ) {
                GlowCircleButton(
                    icon = GlowIcons.Back,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack,
                    surface = Modifier.glass(
                        source = glass,
                        shape = CircleShape,
                        blurRadius = 4.dp,
                        refractionHeight = 12.dp,
                        refractionAmount = 22.dp,
                        castShadow = false
                    )
                )
            }
            over()
        }
    }
}
