package com.yugentech.quill.ui.common.glow

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/**
 * The colours of the Glow look, as in Hajime: a near-black (or near-white) page with round panels
 * on it, under a blurred light in the green and gold of Quill's feather.
 */
@Immutable
data class GlowColors(
    val page: Color,
    /** Text and drawing on the page and its panels. */
    val text: Color,
    val muted: Color,
    /** The panel that holds the main action, and the quieter one for lists under it. */
    val panel: Color,
    val listPanel: Color,
    /** Buttons and tiles on a panel. */
    val tile: Color,
    /** The chosen one of a set, and the strongest round buttons. */
    val selected: Color,
    val onSelected: Color,
    /** Round buttons straight on the glow. */
    val onGlow: Color,
    /** A switch that's on; [onAccent] is readable on it. */
    val accent: Color,
    val onAccent: Color,
    /** Solid blocks beside an [accent] one: the feather's gold, with [onAccent] on it, and a deep green. */
    val gold: Color,
    val deep: Color,
    val onDeep: Color,
    /** A stronger [accent], for text and drawing on a panel. */
    val strong: Color,
    val line: Color,
    /** What the glow is painted on, then its five lights. */
    val glowBase: Color,
    val lights: List<Color>
)

val LocalGlow = staticCompositionLocalOf<GlowColors> { error("Not inside GlowTheme") }

private val LocalInGlow = staticCompositionLocalOf { false }

/**
 * Wraps a screen in the Glow look. The Material colours are set to match, so shared components
 * fit in without knowing about it.
 */
@Composable
fun GlowTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val glow = remember(base) { glowColors(base) }
    CompositionLocalProvider(
        LocalGlow provides glow,
        LocalInGlow provides true,
        LocalContentColor provides glow.text
    ) {
        MaterialTheme(
            colorScheme = remember(base, glow) { base.withGlow(glow) },
            content = content
        )
    }
}

/** For sheets and menus, which also open from screens that aren't in the Glow look yet. */
@Composable
internal fun GlowPopupTheme(content: @Composable () -> Unit) {
    if (LocalInGlow.current) content() else GlowTheme(content)
}

/** A Glow text style: the theme's font at [size], set tight when it's large. */
@Composable
fun glowStyle(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    tracking: TextUnit = 0.em
): TextStyle = MaterialTheme.typography.bodyLarge.copy(
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = weight,
    letterSpacing = tracking
)

private val Ink = Color(0xFF181214)

/** How strong the lights are, against Hajime's pink: a green as vivid as that would be neon. */
private const val Calm = 0.66f

/** From the green round to the gold in the feather. */
private const val Gold = -27f

/** Everything from the app's own green, in its light, dark and black versions. */
internal fun glowColors(scheme: ColorScheme): GlowColors {
    val dark = scheme.background.luminance() < 0.5f
    val (hue, strength) = hueOf(scheme.primary)
    fun vivid(shift: Float, saturation: Float, lightness: Float) =
        Color.hsl((hue + shift + 360f) % 360f, saturation * strength * Calm, lightness)
    fun neutral(saturation: Float, lightness: Float) = Color.hsl(hue, saturation * strength, lightness)

    val accent = vivid(-3f, 1f, 0.71f).atLeastAsLightAs(0.30f)
    val gold = vivid(Gold, 1.3f, 0.7f).atLeastAsLightAs(0.42f)
    val deep = vivid(-3f, 0.7f, 0.3f).atMostAsLightAs(0.1f)
    return if (dark) {
        // AMOLED black stays black.
        val black = scheme.background == Color.Black
        val page = if (black) Color.Black else neutral(0.14f, 0.082f)
        GlowColors(
            page = page,
            text = Color.White,
            muted = neutral(0.12f, 0.77f),
            panel = page,
            listPanel = neutral(0.125f, if (black) 0.07f else 0.125f),
            tile = neutral(0.094f, 0.207f),
            selected = Color.White,
            onSelected = Ink,
            onGlow = neutral(0.18f, 0.133f).copy(alpha = 0.55f),
            accent = accent,
            onAccent = Ink,
            gold = gold,
            deep = deep,
            onDeep = Color.White,
            strong = vivid(-2f, 1f, 0.775f).atLeastAsLightAs(0.32f),
            line = neutral(0.12f, 0.18f),
            glowBase = neutral(0.10f, 0.59f),
            // Dark enough for the white text over them, whatever the hue and wherever they drift.
            lights = listOf(
                vivid(-4f, 1f, 0.62f),
                vivid(Gold, 1f, 0.55f),
                neutral(0.10f, 0.765f),
                vivid(-5f, 0.75f, 0.51f),
                vivid(-3f, 1f, 0.66f)
            ).mapIndexed { i, light -> light.atMostAsLightAs(if (i == 2) 0.32f else 0.29f) }
        )
    } else {
        GlowColors(
            page = neutral(0.2f, 0.94f),
            text = Ink,
            muted = neutral(0.07f, 0.37f),
            panel = Color.White,
            listPanel = Color.White,
            tile = neutral(0.23f, 0.94f),
            selected = Ink,
            onSelected = Color.White,
            onGlow = Color.White.copy(alpha = 0.62f),
            accent = accent,
            onAccent = Ink,
            gold = gold,
            deep = deep,
            onDeep = Color.White,
            strong = vivid(-3f, 0.62f, 0.48f).atMostAsLightAs(0.16f),
            line = neutral(0.18f, 0.90f),
            glowBase = neutral(0.35f, 0.915f),
            lights = listOf(
                vivid(-3f, 1f, 0.69f),
                vivid(Gold, 1.3f, 0.68f),
                Color.White,
                vivid(-3f, 1f, 0.77f),
                vivid(0f, 1f, 0.76f)
            ).map { it.atLeastAsLightAs(0.34f) }
        )
    }
}

private fun ColorScheme.withGlow(glow: GlowColors): ColorScheme = copy(
    primary = glow.strong,
    onPrimary = glow.onSelected,
    primaryContainer = glow.selected,
    onPrimaryContainer = glow.onSelected,
    secondaryContainer = glow.tile,
    onSecondaryContainer = glow.text,
    tertiaryContainer = glow.tile,
    onTertiaryContainer = glow.text,
    background = glow.page,
    onBackground = glow.text,
    surface = glow.page,
    onSurface = glow.text,
    onSurfaceVariant = glow.muted,
    surfaceContainerLowest = glow.page,
    surfaceContainerLow = glow.listPanel,
    surfaceContainer = glow.listPanel,
    surfaceContainerHigh = glow.tile,
    surfaceContainerHighest = glow.tile,
    outlineVariant = glow.line
)

private fun hueOf(color: Color): Pair<Float, Float> {
    val max = maxOf(color.red, color.green, color.blue)
    val min = minOf(color.red, color.green, color.blue)
    val range = max - min
    if (range < 0.001f) return 0f to 0f
    val sextant = when (max) {
        color.red -> (color.green - color.blue) / range
        color.green -> (color.blue - color.red) / range + 2f
        else -> (color.red - color.green) / range + 4f
    }
    return (sextant * 60f + 360f) % 360f to (range / 0.2f).coerceAtMost(1f)
}

private fun Color.atMostAsLightAs(luminance: Float): Color = towards(Color.Black) { it.luminance() <= luminance }

private fun Color.atLeastAsLightAs(luminance: Float): Color = towards(Color.White) { it.luminance() >= luminance }

/** Mixed with [end] only as far as it takes to be [enough]. */
private inline fun Color.towards(end: Color, enough: (Color) -> Boolean): Color {
    for (step in 0..20) {
        val mixed = lerp(this, end, step / 20f)
        if (enough(mixed)) return mixed
    }
    return end
}
