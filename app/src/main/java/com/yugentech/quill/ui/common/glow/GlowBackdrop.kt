package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

private val GlowHeight = 470.dp

/** How fast the scene moves up as the page scrolls, as a share of the page's own speed. */
private const val ParallaxSpeed = 0.5f

private const val DriftLoopSeconds = 66

/** Everything moves so little at a time that about 30 steps a second look smooth. */
private const val DriftStepMillis = 30L

/**
 * The [scene] behind the top of a screen, melting into the page below. It drifts gently,
 * round a loop of [DriftLoopSeconds]. As the page is [scrolled] the scene follows more slowly, so it
 * seems further away, and fades out by the time the page has moved the scene's height.
 */
@Composable
fun GlowBackdrop(
    topInset: Dp,
    scrolled: () -> Float,
    modifier: Modifier = Modifier,
    scene: GlowScene = GlowScene.Lights
) {
    val glow = LocalGlow.current
    val height = GlowHeight + topInset
    val turn = rememberDrift(height, scrolled = scrolled)
    Spacer(
        modifier
            .graphicsLayer {
                val moved = scrolled().coerceIn(0f, size.height)
                translationY = -moved * ParallaxSpeed
                alpha = 1f - moved / size.height
            }
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .drawWithCache {
                val drawing = sceneDrawing(scene, glow, topInset.toPx())
                val melt = Brush.verticalGradient(
                    scene.meltFrom to glow.page.copy(alpha = 0f),
                    scene.meltTo to glow.page
                )
                onDrawBehind {
                    // Read only here, so each step redraws the glow and recomposes nothing.
                    drawing(turn.floatValue * 2f * PI.toFloat())
                    drawRect(melt)
                }
            }
    )
}

/**
 * Every screen's glow reads the same clock, so going from one to another carries on the same
 * movement.
 */
@Composable
private fun rememberDrift(height: Dp, scrolled: () -> Float): FloatState {
    val turn = remember { mutableFloatStateOf(DriftClock.turn) }
    val currentScrolled by rememberUpdatedState(scrolled)
    val heightPx = with(LocalDensity.current) { height.toPx() }
    LaunchedEffect(heightPx) {
        if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        snapshotFlow { currentScrolled() < heightPx }.distinctUntilChanged().collectLatest { inSight ->
            while (inSight) {
                withFrameNanos { now -> turn.floatValue = DriftClock.at(now) }
                delay(DriftStepMillis)
            }
        }
    }
    return turn
}

private object DriftClock {
    private const val LoopNanos = DriftLoopSeconds * 1_000_000_000L
    private var startedAt: Long? = null

    var turn = 0f
        private set

    fun at(now: Long): Float {
        val start = startedAt ?: now.also { startedAt = it }
        turn = ((now - start) % LoopNanos).toFloat() / LoopNanos
        return turn
    }
}
