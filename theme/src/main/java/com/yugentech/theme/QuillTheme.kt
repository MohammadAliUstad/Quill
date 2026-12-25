package com.yugentech.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalHapticFeedback
import com.yugentech.theme.builder.GoogleSansFlex
import com.yugentech.theme.builder.getColorScheme
import com.yugentech.theme.builder.getTypography
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.tokens.LocalDesignTokens
import com.yugentech.theme.tokens.TokensCompact

private val QuillTypography = getTypography(GoogleSansFlex)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuillTheme(
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = themeConfiguration.themeMode.isDark()

    // Provide the tokens and haptics to the entire UI tree
    CompositionLocalProvider(
        LocalDesignTokens provides TokensCompact,
        LocalHapticFeedback provides rememberGatedHaptics(hapticsEnabled)
    ) {
        MaterialTheme(
            colorScheme = getColorScheme(isDark = isDark, isAmoled = themeConfiguration.isAmoledMode),
            typography = QuillTypography,
            content = content,
            motionScheme = MotionScheme.expressive()
        )
    }
}
