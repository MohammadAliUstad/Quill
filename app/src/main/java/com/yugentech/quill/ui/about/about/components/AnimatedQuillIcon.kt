package com.yugentech.quill.ui.about.about.components

import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.yugentech.quill.R

/** Quill's feather, its outline in [ink], drawn again each time [isAnimating] turns true. */
@Composable
fun AnimatedQuillIcon(
    isAnimating: Boolean,
    ink: Color,
    modifier: Modifier = Modifier
) {
    val inked = remember(ink) { inkFilter(ink) }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(R.drawable.avd_quill)
            }
        },
        update = { imageView ->
            imageView.colorFilter = inked
            if (isAnimating) {
                (imageView.drawable as? Animatable)?.start()
            }
        }
    )
}

// The two colours in avd_quill.xml: the ivory outline and the gold vane
private val Ivory = Color(0xFFF5EDD6)
private val Gold = Color(0xFFE0B01C)

/**
 * Turns the ivory outline into [ink] and leaves the gold as it is. Blue is what sets the two
 * colours apart, so every channel is worked out from it.
 */
private fun inkFilter(ink: Color): ColorMatrixColorFilter {
    fun row(from: Float, to: Float): FloatArray {
        val slope = (to - from) / (Ivory.blue - Gold.blue)
        return floatArrayOf(0f, 0f, slope, 0f, (from - Gold.blue * slope) * 255f)
    }
    return ColorMatrixColorFilter(
        row(Gold.red, ink.red) +
            row(Gold.green, ink.green) +
            row(Gold.blue, ink.blue) +
            floatArrayOf(0f, 0f, 0f, 1f, 0f)
    )
}
