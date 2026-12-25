package com.yugentech.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.math.hypot
import kotlin.math.max

private const val REVEAL_MS = 600
private const val FADE_MS = 350

/** The fade between the looks: light, dark and AMOLED black. */
const val SLOW_FADE_MS = 550

/** How a theme change shows: a circle opening from a point, or the whole screen fading across. */
internal enum class RevealStyle { Circle, Fade }

/** Runs a theme change behind an animation: what was on screen is frozen, and goes away over the new look. */
class ThemeRevealController internal constructor(private val scope: CoroutineScope) {
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
    internal var origin by mutableStateOf(Offset.Zero)
    internal var style by mutableStateOf(RevealStyle.Circle)
    internal val progress = Animatable(1f)
    internal var host: LayoutCoordinates? = null

    /** What [themeRevealExempt] keeps the old look off, by who asked. */
    internal val exempt = mutableMapOf<Any, LayoutCoordinates>()

    /** True while the old look is still going away. */
    val changing: Boolean get() = snapshot != null

    /** How far the change has got, from 0 to 1, eased as the screen's is. */
    val fraction: Float get() = progress.value

    internal var capture: (suspend () -> ImageBitmap?)? = null

    fun reveal(origin: Offset, change: () -> Unit) = run(RevealStyle.Circle, origin, REVEAL_MS, change)

    fun fade(change: () -> Unit, durationMs: Int = FADE_MS) = run(RevealStyle.Fade, Offset.Zero, durationMs, change)

    private fun run(kind: RevealStyle, at: Offset, durationMs: Int, change: () -> Unit) {
        if (snapshot != null) {
            change()
            return
        }
        scope.launch {
            val frozen = capture?.invoke()
            if (frozen == null) {
                change()
                return@launch
            }
            snapshot = frozen
            origin = at
            style = kind
            progress.snapTo(0f)
            change()
            try {
                progress.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
            } finally {
                snapshot = null
            }
        }
    }

    /** Everything [exempt] in [ThemeRevealHost]'s space, as one shape; null if there's nothing. */
    internal fun holes(): Path? {
        val inside = host?.takeIf { it.isAttached } ?: return null
        var path: Path? = null
        exempt.values.forEach { area ->
            if (!area.isAttached) return@forEach
            val rect = inside.localBoundingBoxOf(area, clipBounds = true)
            if (rect.isEmpty) return@forEach
            (path ?: Path().also { path = it }).addRect(rect)
        }
        return path
    }
}

/** Null outside [ThemeRevealHost], in which case callers just apply the change. */
val LocalThemeReveal = staticCompositionLocalOf<ThemeRevealController?> { null }

/** Wraps the whole app, so the change covers every pixel. Put it inside [QuillTheme]'s content. */
@Composable
fun ThemeRevealHost(content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val controller = remember {
        ThemeRevealController(scope).apply {
            capture = {
                runCatching { layer.toImageBitmap() }
                    .onFailure { Timber.w(it, "Couldn't capture the screen for the theme change") }
                    .getOrNull()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { controller.host = it }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
                val old = controller.snapshot ?: return@drawWithContent
                // The old look over the new, except where something animates the change itself.
                val holes = controller.holes()
                if (holes == null) {
                    drawOld(controller, old)
                } else {
                    clipPath(holes, clipOp = ClipOp.Difference) { drawOld(controller, old) }
                }
            }
    ) {
        CompositionLocalProvider(LocalThemeReveal provides controller, content = content)
    }
}

private fun DrawScope.drawOld(controller: ThemeRevealController, old: ImageBitmap) {
    when (controller.style) {
        RevealStyle.Fade -> drawImage(old, alpha = 1f - controller.fraction)
        RevealStyle.Circle -> {
            val origin = controller.origin
            val maxRadius = hypot(
                max(origin.x, size.width - origin.x),
                max(origin.y, size.height - origin.y)
            )
            val hole = Path().apply { addOval(Rect(origin, maxRadius * controller.fraction)) }
            clipPath(hole, clipOp = ClipOp.Difference) { drawImage(old) }
        }
    }
}

/**
 * Keeps this element out of a theme change's fade: the old look isn't laid over it, so it shows the
 * new one at once and can animate the change its own way (a label sliding, say). [background] is
 * the colour behind it; the old one fades out over it just as it does around it, so no edge shows.
 */
fun Modifier.themeRevealExempt(background: Color): Modifier = composed {
    val controller = LocalThemeReveal.current ?: return@composed this
    val key = remember { Any() }
    DisposableEffect(controller) { onDispose { controller.exempt.remove(key) } }

    // The colour from before the change, kept until it has faded out.
    var before by remember { mutableStateOf(background) }
    val changing = controller.changing
    LaunchedEffect(background, changing) { if (!changing) before = background }

    onGloballyPositioned { controller.exempt[key] = it }
        .drawBehind {
            // Over the new look behind it, the old colour going as it goes everywhere else.
            if (controller.changing && controller.style == RevealStyle.Fade) {
                drawRect(before, alpha = 1f - controller.fraction)
            }
        }
}
