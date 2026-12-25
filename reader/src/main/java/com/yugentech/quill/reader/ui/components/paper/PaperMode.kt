package com.yugentech.quill.reader.ui.components.paper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.yugentech.quill.reader.settings.model.PaperSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LIGHT_EVERY_MS = 100L

/** The lamp moves over the page at most this often, and only once the phone has really turned. */
private const val LAMP_EVERY_MS = 50L
private const val LAMP_NOTICED = 0.02f

/** What a screen gives off at full brightness if it doesn't say, or says something unlikely. */
private const val USUAL_PEAK_NITS = 1000f

/**
 * The paper the book is printed on while Paper mode is on, or null when it isn't. Keeps the light on
 * the page right for the room: how bright the screen is, how warm, and where the lamp is.
 *
 * @param steady whether the screen may be kept brighter than the page, with [PaperSheet.dim] making
 * up for it. Not while something that isn't dimmed is showing
 */
@Composable
internal fun rememberPaperSheet(settings: PaperSettings, eInk: Boolean, steady: Boolean): PaperSheet? {
    if (!settings.enabled) return null
    val context = LocalContext.current
    val sheet by produceState<PaperSheet?>(null) {
        val pixelsPerMm = context.resources.displayMetrics.xdpi / 25.4f
        value = withContext(Dispatchers.Default) { PaperSheet(PaperGrain.create(pixelsPerMm)) }
    }
    val paper = sheet ?: return null
    SideEffect { paper.eInk = eInk }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val window = LocalActivity.current?.window
    val view = LocalView.current
    val sensors = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }

    if (paper.isFull) {
        LaunchedEffect(paper) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                sensors.readings(Sensor.TYPE_GRAVITY).collect { up ->
                    val lamp = PaperLight.lamp(turnedWithScreen(up, view))
                    if (lamp.indices.any { abs(lamp[it] - paper.lamp[it]) > LAMP_NOTICED }) {
                        // Part of the way: a hand is never quite still
                        val old = paper.lamp
                        paper.lamp = FloatArray(3) { old[it] + (lamp[it] - old[it]) * 0.35f }
                    }
                    delay(LAMP_EVERY_MS)
                }
            }
        }
    }

    if (!settings.followsLight) {
        SideEffect {
            paper.dim = 0f
            paper.tint = PaperLight.tint(settings.warmth, 0f)
        }
        return paper
    }

    var lux by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(paper) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var reading: Float? = null
            launch { sensors.readings(Sensor.TYPE_LIGHT).collect { reading = it[0] } }
            val room = RoomLight()
            while (true) {
                reading?.let { lux = room.follow(it, LIGHT_EVERY_MS / 1000f) }
                delay(LIGHT_EVERY_MS)
            }
        }
    }

    val current by rememberUpdatedState(settings)
    val steadiness by animateFloatAsState(if (steady) 1f else 0f, tween(500), label = "PaperPanel")
    LaunchedEffect(paper, window) {
        val peak = peakNits(view)
        snapshotFlow {
            lux?.let { Triple(PaperLight.pageLight(it, current.brightness, peak, steadiness), it, current.warmth) }
        }.collect { now ->
            val (light, room, warmth) = now ?: return@collect
            paper.dim = light.dim
            val tint = PaperLight.tint(warmth, PaperLight.candlelight(room))
            if (!tint.contentEquals(paper.tint)) paper.tint = tint
            window?.shine(light.panel)
        }
    }
    DisposableEffect(window) {
        onDispose { window?.shine(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }
    return paper
}

private fun Window.shine(brightness: Float) {
    val now = attributes.screenBrightness
    // Every change goes all the way to the system, so the ones nobody could see aren't made
    if (brightness >= 0f && now > 0f && abs(brightness / now - 1f) < 0.012f) return
    if (brightness == now) return
    attributes = attributes.apply { screenBrightness = brightness }
}

private fun peakNits(view: View): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return USUAL_PEAK_NITS
    val peak = view.display?.hdrCapabilities?.desiredMaxLuminance ?: return USUAL_PEAK_NITS
    return if (peak in 300f..4000f) peak else USUAL_PEAK_NITS
}

private fun SensorManager.readings(type: Int): Flow<FloatArray> = callbackFlow {
    val sensor = getDefaultSensor(type)
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            trySend(event.values.clone())
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }
    if (sensor != null) registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    awaitClose { unregisterListener(listener) }
}.conflate()

/** The phone's own directions stay put when the screen turns: these are the screen's. */
private fun turnedWithScreen(up: FloatArray, view: View): FloatArray = when (view.display?.rotation) {
    Surface.ROTATION_90 -> floatArrayOf(-up[1], up[0], up[2])
    Surface.ROTATION_180 -> floatArrayOf(-up[0], -up[1], up[2])
    Surface.ROTATION_270 -> floatArrayOf(up[1], -up[0], up[2])
    else -> up
}

/** Makes whatever is drawn here look printed on [paper]. */
internal fun Modifier.onPaper(paper: PaperSheet?): Modifier = when {
    paper == null -> this
    paper.isFull -> graphicsLayer { renderEffect = paper.effect(size.width, size.height) }
    // Before Android 13 a page can't be redrawn like that, so the grain is laid over it
    else -> drawWithCache {
        val grain = ShaderBrush(
            BitmapShader(stillGrain(paper), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        )
        onDrawWithContent {
            drawContent()
            drawRect(grain)
        }
    }
}

/** Darkens everything beneath it as much as the screen is brighter than the page should be. */
internal fun Modifier.dimmedLikePaper(paper: PaperSheet): Modifier = drawBehind {
    if (paper.dim > 0.002f) drawRect(Color.Black, alpha = paper.dim)
}

/** The grain as it looks under a lamp that doesn't move, as see-through black and white. */
private fun stillGrain(paper: PaperSheet): Bitmap {
    val size = paper.grain.width
    val pixels = IntArray(size * size)
    paper.grain.getPixels(pixels, 0, size, 0, 0, size, size)
    val lamp = paper.lamp
    for (i in pixels.indices) {
        val across = ((pixels[i] shr 16 and 0xFF) - 128) / 127f
        val down = ((pixels[i] shr 8 and 0xFF) - 128) / 127f
        val relief = -(across * lamp[0] + down * lamp[1]) / maxOf(lamp[2], 0.45f)
        val light = PaperShader.GRAIN * relief + 0.03f * ((pixels[i] and 0xFF) / 255f - 0.5f)
        val alpha = (abs(light) * 255f).roundToInt().coerceIn(0, 255)
        pixels[i] = (alpha shl 24) or if (light > 0f) 0xFFFFFF else 0
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}
