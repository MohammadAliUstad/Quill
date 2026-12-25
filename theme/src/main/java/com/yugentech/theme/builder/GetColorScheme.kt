package com.yugentech.theme.builder

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.yugentech.theme.AppColorSchemes

private val Dark = AppColorSchemes.QuillDarkColorScheme.deepenSurfaces(fraction = 0.12f)
private val Amoled = Dark.toAmoled()

/** The app's colours; [isAmoled] turns the dark ones black. */
fun getColorScheme(isDark: Boolean, isAmoled: Boolean): ColorScheme = when {
    !isDark -> AppColorSchemes.QuillLightColorScheme
    isAmoled -> Amoled
    else -> Dark
}

private fun ColorScheme.deepenSurfaces(fraction: Float): ColorScheme {
    return this.copy(
        background = lerp(this.background, Color.Black, fraction),
        surface = lerp(this.surface, Color.Black, fraction),
        surfaceDim = lerp(this.surfaceDim, Color.Black, fraction),
        surfaceBright = lerp(this.surfaceBright, Color.Black, fraction),
        surfaceContainerLowest = lerp(this.surfaceContainerLowest, Color.Black, fraction),
        surfaceContainerLow = lerp(this.surfaceContainerLow, Color.Black, fraction),
        surfaceContainer = lerp(this.surfaceContainer, Color.Black, fraction),
        surfaceContainerHigh = lerp(this.surfaceContainerHigh, Color.Black, fraction),
        surfaceContainerHighest = lerp(this.surfaceContainerHighest, Color.Black, fraction),
        surfaceVariant = lerp(this.surfaceVariant, Color.Black, fraction * 0.5f),
        onBackground = lerp(this.onBackground, Color.Black, fraction * 0.15f),
        onSurface = lerp(this.onSurface, Color.Black, fraction * 0.15f),
        onSurfaceVariant = lerp(this.onSurfaceVariant, Color.Black, fraction * 0.15f),
    )
}

private fun ColorScheme.toAmoled(): ColorScheme {
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF101010),
        scrim = Color.Black
    )
}
