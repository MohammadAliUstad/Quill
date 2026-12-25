package com.yugentech.quill.reader.ui.components.overlay.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val TrackHeight = 12.dp
private val ChapterGap = 3.dp

/** More chapters than this would be slivers, so the track is drawn whole. */
private const val MAX_SEGMENTS = 40

/**
 * The place in the book, on a track broken into its chapters, each as long as it is in the book.
 *
 * @param chapterStarts where each chapter starts, 0 to 1, in order.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterSlider(
    value: Float,
    chapterStarts: List<Float>,
    interactionSource: MutableInteractionSource,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val read = MaterialTheme.colorScheme.primary
    val unread = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val bounds = remember(chapterStarts) {
        val inner = chapterStarts.filter { it > 0f && it < 1f }
        if (inner.isEmpty() || inner.size >= MAX_SEGMENTS) listOf(0f, 1f) else listOf(0f) + inner + 1f
    }

    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        modifier = modifier,
        thumb = {
            Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(TrackHeight)) {
                // Drawn from the left, then mirrored for right-to-left
                scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) {
                    drawChapters(bounds, unread)
                    clipRect(right = size.width * state.value.coerceIn(0f, 1f)) { drawChapters(bounds, read) }
                }
            }
        }
    )
}

private fun DrawScope.drawChapters(bounds: List<Float>, color: Color) {
    val gap = ChapterGap.toPx()
    bounds.zipWithNext().forEachIndexed { index, (start, end) ->
        val left = start * size.width
        val right = end * size.width - if (index == bounds.size - 2) 0f else gap
        val width = (right - left).coerceAtLeast(1f)
        val radius = minOf(size.height, width) / 2f
        drawRoundRect(color, Offset(left, 0f), Size(width, size.height), CornerRadius(radius))
    }
}
