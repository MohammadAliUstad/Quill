package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yugentech.quill.ui.common.glow.LocalGlow
import kotlin.math.sin
import kotlinx.coroutines.delay

/** How high the line is as it goes from each scene to the next, on the sheet. */
internal const val TO_LIBRARY = 300f
internal const val TO_AIRA = 300f
internal const val TO_HABIT = 40f

private const val WRITING_MS = 2000

/** Draws the line in a sheet's units, whatever size the sheet is on the screen. */
internal class InkPath(
    private val path: Path,
    private val left: Float,
    private val across: Float,
    private val down: Float,
    private val pageWidth: Float
) {
    private var lastX = 0f
    private var lastY = 0f

    private fun at(x: Float, y: Float) {
        lastX = x
        lastY = y
    }

    /** In from the scene before, over the page's edge so no gap shows between the two. */
    fun enter(y: Float) {
        path.moveTo(-OVERHANG, y * down)
        path.lineTo(left, y * down)
        at(left, y * down)
    }

    /** Out to the scene after. */
    fun leave(y: Float) = path.lineTo(pageWidth + OVERHANG, y * down)

    fun moveTo(x: Float, y: Float) {
        at(left + x * across, y * down)
        path.moveTo(lastX, lastY)
    }

    fun lineTo(x: Float, y: Float) {
        at(left + x * across, y * down)
        path.lineTo(lastX, lastY)
    }

    fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        at(left + x3 * across, y3 * down)
        path.cubicTo(left + x1 * across, y1 * down, left + x2 * across, y2 * down, lastX, lastY)
    }

    /** To a point from the last one, setting off and arriving level. */
    fun easeTo(x: Float, y: Float) {
        val (fromX, fromY) = lastX to lastY
        at(left + x * across, y * down)
        val middle = (fromX + lastX) / 2
        path.cubicTo(middle, fromY, middle, lastY, lastX, lastY)
    }

    /** Up to a circle's left side, once round it, and on to its top. */
    fun around(x: Float, y: Float, radius: Float) {
        val round = radius * minOf(across, down)
        val middle = Offset(left + x * across, y * down)
        val side = middle.x - round
        path.cubicTo(side, lastY, side, (lastY + middle.y) / 2, side, middle.y)
        val circle = Rect(middle, round)
        path.arcTo(circle, startAngleDegrees = 180f, sweepAngleDegrees = 180f, forceMoveTo = false)
        path.arcTo(circle, startAngleDegrees = 0f, sweepAngleDegrees = 180f, forceMoveTo = false)
        path.arcTo(circle, startAngleDegrees = 180f, sweepAngleDegrees = 90f, forceMoveTo = false)
        at(middle.x, middle.y - round)
    }

    private companion object {
        const val OVERHANG = 4f
    }
}

private fun SceneFrame.trace(density: Density, size: Size, draw: InkPath.() -> Unit): Path = with(density) {
    Path().also { path ->
        InkPath(
            path = path,
            left = left.toPx(),
            across = columnWidth.toPx() / SHEET_WIDTH,
            down = size.height / SHEET_HEIGHT,
            pageWidth = size.width
        ).draw()
    }
}

/**
 * This scene's part of the one line of ink that runs through the onboarding: faint where it's still
 * to be written, solid as far as [progress] has got.
 */
@Composable
internal fun SceneFrame.InkLine(progress: () -> Float, draw: InkPath.() -> Unit) {
    val ink = LocalGlow.current.text
    val frame = this
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val path = frame.trace(this, size, draw)
                val measure = PathMeasure().apply { setPath(path, false) }
                val length = measure.length
                val written = Path()
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(path, ink.copy(alpha = 0.16f), style = stroke)
                    val done = progress().coerceIn(0f, 1f)
                    if (done > 0f) {
                        written.reset()
                        measure.getSegment(0f, length * done, written, true)
                        drawPath(written, ink, style = stroke)
                    }
                }
            }
    )
}

/**
 * Quill's feather, its nib on the end of the line as it's written. It [waits] at the start in the
 * first scene and [rests] at the end in the last; in between it comes and goes over the page's edge.
 */
@Composable
internal fun SceneFrame.Feather(
    progress: () -> Float,
    draw: InkPath.() -> Unit,
    waits: Boolean = false,
    rests: Boolean = false
) {
    val ink = LocalGlow.current.text
    val frame = this
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val measure = PathMeasure().apply { setPath(frame.trace(this@drawWithCache, size, draw), false) }
                val length = measure.length
                val vane = addPathNodes(FEATHER).toPath()
                val outline = addPathNodes(FEATHER + FEATHER_INSIDE).toPath().apply { fillType = PathFillType.EvenOdd }
                val sized = frame.size(FEATHER_SIZE).toPx() / FEATHER_WIDTH
                onDrawBehind {
                    val done = progress()
                    val shown = if (done <= 0f) waits else if (done >= 1f) rests else true
                    if (!shown) return@onDrawBehind
                    val nib = measure.getPosition(length * done.coerceIn(0f, 1f))
                    // A hand's small movements while it writes, easing in and out of them
                    val writing = 4f * done * (1f - done)
                    withTransform({
                        translate(nib.x, nib.y)
                        rotate(degrees = 6f * writing * sin(done * 56f), pivot = Offset.Zero)
                        scale(sized, sized, pivot = Offset.Zero)
                        translate(-NIB_X, -NIB_Y)
                    }) {
                        drawPath(vane, Gold)
                        drawPath(outline, ink)
                    }
                }
            }
    )
}

/** The line's progress in a scene: it's written once, when the scene is first [active], and stays. */
@Composable
internal fun rememberInk(active: Boolean, startDelay: Long = 150L): Animatable<Float, *> {
    var written by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (written) 1f else 0f) }
    LaunchedEffect(active) {
        if (active && progress.value < 1f) {
            delay(startDelay)
            progress.animateTo(1f, tween(WRITING_MS, easing = FastOutSlowInEasing))
            written = true
        }
    }
    return progress
}

/** Something on the line appears as the ink gets to it, [at] a share of the way along. */
internal fun Modifier.onInk(progress: () -> Float, at: Float): Modifier = graphicsLayer {
    val shown = ((progress() - at) / 0.12f).coerceIn(0f, 1f)
    alpha = shown
    scaleX = 0.7f + 0.3f * shown
    scaleY = 0.7f + 0.3f * shown
}

private val Gold = Color(0xFFE0B01C)

/** The feather as in avd_quill.xml, which is this wide, and where its nib is. */
private const val FEATHER_WIDTH = 260f
private const val NIB_X = 5f
private const val NIB_Y = 229f

/** Its width on the sheet. */
private const val FEATHER_SIZE = 92f

private const val FEATHER =
    "M256.96,7.57C255.45,2.31 249.58,-0.92 243.65,0.23C97.39,28.67 29.03,129.02 0.43,219.54C-0.96,223" +
    ".91 1.09,228.57 5.43,230.92C7.41,232.01 9.65,232.49 11.85,232.38C14.5,220.9 25.97,212.25 39.75,2" +
    "12.19L43,209.45C47.55,205.63 47.77,199.23 43.5,195.16C41.06,192.83 37.67,191.76 34.36,192.01L34." +
    "8,191C35.16,190.53 35.49,190.04 35.77,189.51C38.08,185.18 40.67,182.71 43.26,181.15C45.93,179.54" +
    " 49.33,178.47 53.91,177.88C58.57,177.3 64.01,177.27 70.58,177.47C72.72,177.53 75.03,177.62 77.45" +
    ",177.72C82.1,177.91 87.15,178.12 92.12,178.16C107.78,178.36 125.89,177.21 144.7,169.77C163.62,16" +
    "2.3 182.3,148.85 199.99,125.81C202.73,122.23 202.62,117.49 199.72,114.03C199.38,113.61 199.01,11" +
    "3.24 198.61,112.88C210.4,106.9 220.76,98.81 229.31,89.73C240.75,77.6 249.34,63.37 254.27,49.2C25" +
    "9.16,35.13 260.68,20.41 256.96,7.57Z"

private const val FEATHER_INSIDE =
    "M71.36,157.27C64.77,157.07 57.92,157.03 51.39,157.8C85.97,97.62 143.52,43.94 236.48,22.52C236.53" +
    ",28.74 235.31,35.77 232.73,43.19C228.7,54.77 221.57,66.62 212.07,76.7C193.01,96.94 165.98,108.79" +
    " 135.9,100.57C131.39,99.33 126.51,100.74 123.64,104.09C120.79,107.45 120.55,112.04 123.07,115.61" +
    "C130.32,125.94 144.97,133.01 163.57,133.76C153.98,142.28 144.57,147.73 135.6,151.28C121.03,157.0" +
    "4 106.61,158.13 92.42,157.97C87.75,157.91 83.43,157.74 79.07,157.55C76.54,157.45 73.99,157.35 71" +
    ".36,157.27Z"
