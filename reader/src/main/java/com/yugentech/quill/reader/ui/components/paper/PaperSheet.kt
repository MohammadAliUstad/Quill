package com.yugentech.quill.reader.ui.components.paper

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect

/** How much smaller the picture of the next page is kept. It's only ever seen faintly. */
internal const val GHOST_SCALE = 2

/** How long the next page takes to show through, if it wasn't known in time for the turn. */
private const val APPEARS_MS = 400

/** E-ink flashes to clean its screen once in this many turns. */
private const val REFRESH_EVERY = 6
private const val REFRESH_MS = 90L

/** Paper's look as it is right now, for a page being turned. */
internal class PaperFrame(
    val grain: Bitmap,
    val tint: FloatArray,
    val lamp: FloatArray,
    /** Whether the resting page has every effect too, which takes Android 13. */
    val full: Boolean,
    val ghostStrength: Float,
    val pagePlace: Int,
    val underPlace: Int
)

/**
 * The sheet of paper being read: the light on it, its own patch of grain, and the page lying under
 * it, which shows through.
 */
@Stable
internal class PaperSheet(val grain: Bitmap) {

    var tint by mutableStateOf(floatArrayOf(1f, 1f, 1f))
    var lamp by mutableStateOf(PaperLight.lamp(floatArrayOf(0f, 0.7f, 0.7f)))

    /** How strongly black is laid over the screen, see [PageLight.dim]. */
    var dim by mutableFloatStateOf(0f)

    /** Whether pages change all at once, as on an e-ink screen, instead of being turned. */
    var eInk by mutableStateOf(false)

    /** Which sheet this is. Every one has another patch of the grain. */
    var number by mutableIntStateOf(0)
        private set

    /** How far the page is scrolled, so that the grain moves with the text. */
    var scrolled by mutableIntStateOf(0)

    /** The next page, which shows through this one, and the page after that. */
    var ghost by mutableStateOf<Bitmap?>(null)
        private set
    var ghostAfter: Bitmap? = null
        private set
    private var ghostsBefore: Pair<Bitmap?, Bitmap?> = null to null
    private var appeared by mutableFloatStateOf(1f)

    private var swap by mutableFloatStateOf(0f)
    private var turnsSinceRefresh = 0

    val isFull: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** The book has moved on (or back) from the page in the picture. */
    fun turned(leaving: Bitmap, forward: Boolean) {
        number += if (forward) 1 else -1
        ghostsBefore = ghost to ghostAfter
        if (!isFull) return
        if (forward) {
            ghost = ghostAfter
            ghostAfter = null
        } else {
            ghostAfter = ghost
            ghost = ghostOf(leaving)
        }
    }

    /** The turn was let go, and the book is back on the page it left. */
    fun turnedBack(forward: Boolean) {
        number -= if (forward) 1 else -1
        ghost = ghostsBefore.first
        ghostAfter = ghostsBefore.second
        ghostsBefore = null to null
    }

    /** The book went somewhere else altogether. */
    fun clear() {
        ghost = null
        ghostAfter = null
        ghostsBefore = null to null
    }

    /** The next page is known now, and comes to show through gently. */
    suspend fun showNext(next: Bitmap) {
        appeared = 0f
        ghost = next
        try {
            animate(0f, 1f, animationSpec = tween(APPEARS_MS)) { value, _ -> appeared = value }
        } finally {
            appeared = 1f
        }
    }

    fun keepAfterNext(page: Bitmap) {
        ghostAfter = page
    }

    /** Whether it's time for e-ink's flash. Counts the turn it's asked for. */
    fun needsRefresh(): Boolean = isFull && ++turnsSinceRefresh >= REFRESH_EVERY

    /** Swaps black and white for a moment. [shown] once that's drawn. */
    suspend fun refresh(shown: suspend () -> Unit) {
        turnsSinceRefresh = 0
        swap = 1f
        try {
            shown()
            delay(REFRESH_MS)
        } finally {
            swap = 0f
        }
    }

    fun frame(pageNumber: Int, underNumber: Int) = PaperFrame(
        grain = grain,
        tint = if (isFull) tint else floatArrayOf(1f, 1f, 1f),
        lamp = lamp,
        full = isFull,
        ghostStrength = ghostStrength,
        pagePlace = pageNumber,
        underPlace = underNumber
    )

    private val ghostStrength: Float get() = PaperShader.SHOWS_THROUGH * appeared

    private fun ghostOf(page: Bitmap): Bitmap {
        val small = createBitmap(
            (page.width / GHOST_SCALE).coerceAtLeast(1), (page.height / GHOST_SCALE).coerceAtLeast(1)
        )
        Canvas(small).apply {
            scale(small.width / page.width.toFloat(), small.height / page.height.toFloat())
            drawBitmap(page, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return small
    }

    private var painter: Any? = null

    /** What turns a plain page of this size into paper, or null on an Android too old for it. */
    fun effect(width: Float, height: Float): ComposeRenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || width <= 0f || height <= 0f) return null
        val shader = painter as? RuntimeShader ?: createPainter().also { painter = it }
        val picture = ghost
        shader.setFloatUniform("uSize", width, height)
        shader.setFloatUniform("uTint", tint)
        shader.setFloatUniform("uLamp", lamp)
        shader.setFloatUniform("uGhost", if (picture == null) 0f else ghostStrength)
        shader.setFloatUniform("uSwap", swap)
        val place = placeOf(number)
        shader.setFloatUniform("uPlace", place[0], place[1] + scrolled % PaperGrain.SIZE)
        if (picture != null) shader.setInputShader("next", stretched(picture, width, height))
        return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createPainter() = RuntimeShader(PaperShader.atRest()).apply {
        setFloatUniform("uInk", rgb(PaperShader.INK))
        setFloatUniform("uPaper", rgb(PaperShader.PAPER))
        setFloatUniform("uGrain", PaperShader.GRAIN)
        setFloatUniform("uPress", 1f)
        setInputBuffer("fibres", BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
        val blank = createBitmap(1, 1).apply { eraseColor(PaperShader.PAPER) }
        setInputShader("next", BitmapShader(blank, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun stretched(picture: Bitmap, width: Float, height: Float) =
        BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            filterMode = BitmapShader.FILTER_MODE_LINEAR
            setLocalMatrix(Matrix().apply { setScale(width / picture.width, height / picture.height) })
        }

    companion object {
        /** Where on the grain a sheet is cut from: far from its neighbours', and always the same. */
        fun placeOf(number: Int): FloatArray = floatArrayOf(
            Math.floorMod(number * 379, PaperGrain.SIZE).toFloat(),
            Math.floorMod(number * 613, PaperGrain.SIZE).toFloat()
        )

        fun rgb(color: Int): FloatArray = floatArrayOf(
            (color shr 16 and 0xFF) / 255f, (color shr 8 and 0xFF) / 255f, (color and 0xFF) / 255f
        )
    }
}
