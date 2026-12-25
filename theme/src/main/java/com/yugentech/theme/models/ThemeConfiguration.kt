package com.yugentech.theme.models

data class ThemeConfiguration(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Black in place of the dark mode's dark greys; does nothing in light. */
    val isAmoledMode: Boolean = false
)
