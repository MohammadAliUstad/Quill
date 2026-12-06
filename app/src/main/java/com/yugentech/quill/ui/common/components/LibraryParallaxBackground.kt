package com.yugentech.quill.ui.common.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.delay

// One cover in the background stack, with its own fade-in.
private class BackgroundLayer(val url: String?) {
    val alpha = Animatable(0f)
}

private const val BACKGROUND_FADE_MILLIS = 600

// How long the carousel must rest on a page before the background starts changing to it.
private const val BACKGROUND_SETTLE_MILLIS = 250L

@Composable
fun LibraryParallaxBackground(
    coverUrl: String?,
    scrollOffset: Int,
    headerHeight: Dp
) {
    val bgColor = MaterialTheme.colorScheme.background
    val context = LocalContext.current

    // Covers stacked bottom to top. A new cover goes on top and fades in over the old one; once
    // it is fully shown, everything under it is dropped. If another change comes mid-fade, the
    // half-faded cover just stays where it is under the newer one, so nothing ever jumps.
    val layers = remember { mutableStateListOf<BackgroundLayer>() }

    LaunchedEffect(coverUrl) {
        if (layers.lastOrNull()?.url == coverUrl) return@LaunchedEffect

        // Wait a moment before switching. If the user swipes on (1 → 2 → 3 quickly), this effect
        // is cancelled and restarted for the next cover, so the in-between cover is never shown.
        if (layers.isNotEmpty()) delay(BACKGROUND_SETTLE_MILLIS)

        // Load the cover first, so the fade never starts on an empty image (that was the blink).
        if (coverUrl != null) {
            context.imageLoader.execute(ImageRequest.Builder(context).data(coverUrl).build())
        }

        val layer = BackgroundLayer(coverUrl)
        layers += layer
        if (layers.size == 1) {
            layer.alpha.snapTo(1f)
        } else {
            // Eases in and out evenly, so the fade starts and ends gently.
            layer.alpha.animateTo(1f, tween(BACKGROUND_FADE_MILLIS, easing = EaseInOutSine))
        }

        val index = layers.indexOf(layer)
        if (index > 0) layers.removeRange(0, index)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
            .graphicsLayer {
                translationY = -scrollOffset * 0.5f

                val fadeStart = 0f
                val fadeEnd = size.height
                val currentAlpha = 1f - ((scrollOffset - fadeStart) / (fadeEnd - fadeStart))

                alpha = currentAlpha.coerceIn(0f, 1f)

                clip = true
            }
    ) {
        // The 50% see-through is on the whole stack, so two covers overlapping mid-fade don't
        // look darker than one.
        Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f }) {
            layers.forEach { layer ->
                key(layer) {
                    AsyncImage(
                        model = layer.url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = layer.alpha.value }
                            .blur(radius = 10.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to bgColor.copy(alpha = 0.0f),
                        0.5f to bgColor.copy(alpha = 0.0f),
                        0.8f to bgColor.copy(alpha = 0.8f),
                        1.0f to bgColor
                    )
                )
        )
    }
}
