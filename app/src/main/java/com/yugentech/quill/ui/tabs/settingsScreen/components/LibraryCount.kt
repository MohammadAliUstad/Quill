package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.insights.engine.LibraryStats
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.SWAP_TEXT_MS
import com.yugentech.quill.ui.common.glow.SwapText
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.theme.layout.isCompactHeight
import kotlin.math.roundToInt

/**
 * How many books are in the library: the number, large, then a row of ticks for
 * the finished, the ones being read and the ones still waiting.
 */
@Composable
internal fun LibraryCount(library: LibraryStats, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    val finished = stringResource(R.string.count_finished, library.finished)
    val reading = stringResource(R.string.count_reading, library.inProgress)
    val waiting = stringResource(R.string.count_not_started, library.notStarted)
    Column(modifier) {
        Row {
            val big = if (library.total < 1000 && !isCompactHeight()) 104.sp else 76.sp
            SwapText(
                text = "${library.total}",
                style = glowStyle(big, big, FontWeight.Light, tracking = (-0.06).em),
                color = glow.text,
                maxLines = 1,
                resize = true,
                modifier = Modifier.alignByBaseline()
            )
            SwapText(
                text = pluralStringResource(R.plurals.count_in_library, library.total),
                style = glowStyle(24.sp, 30.sp, tracking = (-0.02).em),
                color = glow.text,
                modifier = Modifier.padding(start = 12.dp).weight(1f).alignByBaseline()
            )
        }
        if (library.total == 0) return@Column
        Spacer(Modifier.height(22.dp))
        BookTicks(library, description = "$finished, $reading, $waiting")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            val style = glowStyle(16.sp, 22.sp, FontWeight.Medium)
            SwapText(finished, style = style, color = glow.text, resize = true)
            SwapText(reading, style = style, color = glow.text, resize = true)
            if (library.notStarted > 0) SwapText(waiting, style = style, color = glow.text, resize = true)
        }
    }
}

@Composable
private fun BookTicks(library: LibraryStats, description: String) {
    val glow = LocalGlow.current
    val total = library.total
    val shownFinished by animateFloatAsState(library.finished.toFloat(), tween(SWAP_TEXT_MS * 2), label = "finishedTicks")
    val shownReading by animateFloatAsState(library.inProgress.toFloat(), tween(SWAP_TEXT_MS * 2), label = "readingTicks")
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .semantics { contentDescription = description }
    ) {
        val gap = 2.dp.toPx()
        // A few books get a few broad ticks, up to as many as there's room for
        val count = maxOf(total, FEWEST_TICKS).coerceAtMost((size.width / (gap * 2)).toInt()).coerceAtLeast(1)
        val step = (size.width + gap) / count
        // Any at all show as at least one tick
        fun ticksFor(books: Float) = if (books <= 0f) 0 else (books / total * count).roundToInt().coerceAtLeast(1)
        val finishedTicks = ticksFor(shownFinished)
        val readingTicks = ticksFor(shownReading)
        repeat(count) { i ->
            val (share, color) = when {
                i < finishedTicks -> 1f to glow.text
                i < finishedTicks + readingTicks -> 0.7f to glow.text
                else -> 0.36f to glow.text.copy(alpha = 0.5f)
            }
            drawRect(color, topLeft = Offset(i * step, 0f), size = Size(step - gap, size.height * share))
        }
    }
}

/** A library has far fewer books than Hajime has kanji: this many ticks still look like ticks. */
private const val FEWEST_TICKS = 60
