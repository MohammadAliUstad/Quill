package com.yugentech.theme.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyant.backdrop.shadow.Shadow as BackdropShadow

/** The lens is a runtime shader, which Android 13 brought. Before it, the glass is only frosted. */
private val isLiquidSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

private val ShadowInk = Color(0xFF1C1E16)

/**
 * What a piece of glass looks through at: the page marked with [glassSource].
 *
 * Glass can't look at itself, so whatever wears [glass] has to sit beside the page (over it, in the
 * same Box or in a Scaffold's bars), never inside it.
 */
@Stable
class GlassSource internal constructor(
    internal val backdrop: LayerBackdrop?,
    internal val haze: HazeState
)

/**
 * The page behind the glass in a bar or a floating button. Null inside the page itself, and where
 * nothing is there to look through at: glass is then a plain fill of its own colour.
 */
val LocalGlassSource = compositionLocalOf<GlassSource?> { null }

/** [background] is painted behind the page as the glass sees it, wherever the page has gaps. */
@Composable
fun rememberGlassSource(background: Color = MaterialTheme.colorScheme.background): GlassSource {
    val currentBackground by rememberUpdatedState(background)
    val onDraw: ContentDrawScope.() -> Unit = remember {
        {
            drawRect(currentBackground)
            drawContent()
        }
    }
    val backdrop = rememberLayerBackdrop(onDraw = onDraw)
    val haze = rememberHazeState()
    return remember(backdrop, haze) { GlassSource(backdrop, haze) }
}

/**
 * A source for glass that is only frosted, on any version: for a page with a view of its own in it
 * (a web page, a GL surface). The lens would have it drawn twice a frame, which such views don't
 * take well.
 */
@Composable
fun rememberFrostedGlassSource(): GlassSource {
    val haze = rememberHazeState()
    return remember(haze) { GlassSource(backdrop = null, haze = haze) }
}

/** Marks the page that [source]'s glass looks through at. */
fun Modifier.glassSource(source: GlassSource): Modifier =
    if (source.backdrop != null && isLiquidSupported) layerBackdrop(source.backdrop) else hazeSource(source.haze)

/** The usual colour in the glass: enough of it to keep icons readable over a book cover. */
@Composable
@ReadOnlyComposable
fun glassTint(): Color {
    val colors = MaterialTheme.colorScheme
    return if (isDarkTheme()) colors.surfaceContainerHigh.copy(alpha = 0.58f)
    else colors.surfaceContainerLow.copy(alpha = 0.5f)
}

/**
 * Liquid glass over [source]: the page behind it blurred, and bent along the edge as through a
 * lens. Frosted glass before Android 13, and a plain fill with no [source].
 *
 * [tint] is the colour in the glass, its alpha how much of the page it hides. Keep
 * [refractionHeight] (how far in from the edge the bend reaches) within the corner radius.
 */
@Composable
fun Modifier.glass(
    source: GlassSource?,
    shape: CornerBasedShape,
    tint: Color = glassTint(),
    blurRadius: Dp = 6.dp,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 28.dp,
    castShadow: Boolean = true
): Modifier {
    val isDark = isDarkTheme()
    val hasShadow = castShadow && !isDark

    val backdrop = source?.backdrop
    if (backdrop != null && isLiquidSupported) {
        return drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                lens(refractionHeight.toPx(), refractionAmount.toPx(), depthEffect = true)
            },
            highlight = { Highlight.Default },
            shadow = {
                if (hasShadow) {
                    BackdropShadow(
                        radius = 26.dp,
                        offset = DpOffset(0.dp, 8.dp),
                        color = ShadowInk.copy(alpha = 0.14f)
                    )
                } else null
            },
            onDrawSurface = { drawRect(tint) }
        )
    }

    val shadow = if (hasShadow) {
        Modifier.dropShadow(
            shape,
            Shadow(radius = 30.dp, color = ShadowInk.copy(alpha = 0.12f), offset = DpOffset(0.dp, 10.dp))
        )
    } else Modifier
    val solid = tint.copy(alpha = 1f)
    val fill = if (source != null) {
        Modifier.hazeEffect(
            state = source.haze,
            style = HazeStyle(
                backgroundColor = MaterialTheme.colorScheme.background,
                tints = listOf(HazeTint(tint)),
                blurRadius = 22.dp,
                noiseFactor = 0f,
                // Where even the blur isn't available (Android 11 and older)
                fallbackTint = HazeTint(solid)
            )
        )
    } else Modifier.background(solid)
    val rim = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    return this then shadow.clip(shape).then(fill).border(1.dp, rim, shape)
}

@Composable
@ReadOnlyComposable
private fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
