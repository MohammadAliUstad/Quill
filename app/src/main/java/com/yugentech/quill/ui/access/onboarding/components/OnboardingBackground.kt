package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yugentech.quill.ui.common.glow.GlowBackdrop
import com.yugentech.quill.ui.common.glow.GlowTheme
import com.yugentech.quill.ui.common.glow.LocalGlow

/** The first run, and the onboarding opened again from Settings. */
val OnboardingRoutes = setOf("onboarding", "onboarding_replay")

/** The glow behind the onboarding, drawn by the nav host so it keeps still as the screen on it moves. */
@Composable
fun OnboardingBackground() {
    GlowTheme {
        Box(Modifier.fillMaxSize().background(LocalGlow.current.page)) {
            GlowBackdrop(
                topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                scrolled = { 0f }
            )
        }
    }
}
