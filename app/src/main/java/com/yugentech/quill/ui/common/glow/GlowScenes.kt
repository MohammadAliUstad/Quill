package com.yugentech.quill.ui.common.glow

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** What [GlowBackdrop] draws behind the top of a screen. */
enum class GlowScene(
    /** Where it starts melting into the page and where it's gone, as shares of its height. */
    val meltFrom: Float,
    val meltTo: Float
) {
    /** Five blurred lights: Settings. */
    Lights(meltFrom = 0.42f, meltTo = 0.96f),

    /** Pages opened over the tabs: bands of colour, like the sky in a woodblock print. */
    Dawn(meltFrom = 0.66f, meltTo = 1f)
}

/** Draws a scene with its movement at an angle, in radians, round the loop. */
internal typealias SceneDrawing = DrawScope.(angle: Float) -> Unit

/** Everything that can be worked out once for [scene]. [top] is the height of the status bar. */
internal fun CacheDrawScope.sceneDrawing(scene: GlowScene, glow: GlowColors, top: Float): SceneDrawing =
    when (scene) {
        GlowScene.Lights -> lights(glow, top)
        GlowScene.Dawn -> dawn(glow, top)
    }

private class Light(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val blur: Float,
    val drift: Drift
)

/**
 * A light's slow path around its place: how far it goes [across] and [along], how many times it
 * does so in a loop (whole numbers, so the loop has no seam), and where it starts.
 */
private class Drift(val across: Float, val along: Float, val acrossTurns: Int, val alongTurns: Int, val start: Float)

/**
 * The third is the pale, quiet space above the colours: they wander mostly sideways, the upper ones
 * hardly rising at all, so it stays clear.
 */
private val Lights = listOf(
    Light(-90f, 60f, 300f, 260f, 46f, Drift(67f, 12f, 5, 7, 0f)),
    Light(120f, 150f, 330f, 240f, 50f, Drift(-75f, 24f, 4, 6, 1.7f)),
    Light(200f, -70f, 240f, 190f, 44f, Drift(30f, 6f, 3, 5, 3.1f)),
    Light(30f, 250f, 200f, 170f, 46f, Drift(81f, 28f, 6, 5, 4.4f)),
    Light(250f, 60f, 150f, 130f, 40f, Drift(-58f, 12f, 7, 4, 5.6f))
)

/** The width the lights are placed for; they spread with a wider screen. */
private const val DrawnWidth = 390f

private val Falloff = listOf(0f to 0.97f, 0.3f to 0.88f, 0.45f to 0.73f, 0.62f to 0.46f, 0.8f to 0.17f, 0.92f to 0.05f, 1f to 0f)

/** A gradient shaped like a blurred oval, not a live blur, so it costs little on any phone. */
private class Oval(
    /** Not "center": a [DrawScope] has one of its own, the canvas's, which would be used instead. */
    val middle: Offset,
    val rx: Float,
    val ry: Float,
    color: Color
) {
    private val brush = Brush.radialGradient(
        *Falloff.map { (at, alpha) -> at to color.copy(alpha = alpha) }.toTypedArray(),
        center = middle,
        radius = rx
    )

    fun drawOn(scope: DrawScope, dx: Float, dy: Float) = with(scope) {
        translate(left = dx, top = dy) {
            scale(scaleX = 1f, scaleY = ry / rx, pivot = middle) {
                drawCircle(brush, radius = rx, center = middle)
            }
        }
    }
}

private fun CacheDrawScope.lights(glow: GlowColors, top: Float): SceneDrawing {
    val unit = 1.dp.toPx()
    val across = size.width / DrawnWidth
    val ovals = Lights.mapIndexed { i, light ->
        Oval(
            middle = Offset((light.left + light.width / 2) * across, (light.top + light.height / 2) * unit + top),
            rx = (light.width / 2 + light.blur * 2) * across,
            ry = (light.height / 2 + light.blur * 2) * unit,
            color = glow.lights[i]
        )
    }
    return { angle ->
        drawRect(glow.glowBase)
        ovals.forEachIndexed { i, oval ->
            val drift = Lights[i].drift
            oval.drawOn(
                scope = this,
                dx = drift.across * across * sin(drift.acrossTurns * angle + drift.start),
                dy = drift.along * unit * cos(drift.alongTurns * angle + drift.start)
            )
        }
    }
}

private fun CacheDrawScope.dawn(glow: GlowColors, top: Float): SceneDrawing {
    val (rose, orange, pale, pink) = glow.lights
    val bands = Brush.verticalGradient(
        0f to pink.copy(alpha = 0.95f),
        0.16f to pink.copy(alpha = 0.35f),
        0.34f to pale.copy(alpha = 0.5f),
        0.62f to orange.copy(alpha = 0.95f),
        0.86f to rose.copy(alpha = 0.9f),
        1f to rose.copy(alpha = 0.6f)
    )
    val middle = size.width / 2
    val across = size.width / DrawnWidth
    val high = Oval(Offset(middle, top + 390.dp.toPx()), 330 * across, 190.dp.toPx(), orange)
    val low = Oval(Offset(middle, top + 430.dp.toPx()), 230 * across, 120.dp.toPx(), rose)
    return { angle ->
        drawRect(glow.glowBase)
        drawRect(bands)
        high.drawOn(this, dx = 50 * across * sin(4 * angle), dy = 0f)
        low.drawOn(this, dx = -60 * across * sin(5 * angle + 1f), dy = 0f)
    }
}
