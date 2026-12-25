package com.yugentech.theme.models

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    /** Whether the app is dark now: as chosen, or as the phone is. */
    @Composable
    @ReadOnlyComposable
    fun isDark(): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> isSystemInDarkTheme()
    }
}
