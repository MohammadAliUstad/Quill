package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle
import kotlinx.coroutines.delay

private class Opening(val line: String, val source: String)

/** Famous first lines, all from public-domain classics Quill's free library carries. */
private val Openings = listOf(
    Opening("Call me Ishmael.", "Herman Melville, Moby-Dick"),
    Opening("It was the best of times, it was the worst of times.", "Charles Dickens, A Tale of Two Cities"),
    Opening(
        "It is a truth universally acknowledged, that a single man in possession of a good fortune, must be in want of a wife.",
        "Jane Austen, Pride and Prejudice"
    ),
    Opening("All happy families are alike; each unhappy family is unhappy in its own way.", "Leo Tolstoy, Anna Karenina")
)

private const val WORD_STEP_MS = 90
private const val WORD_FADE_MS = 280

/** A few loops, as a pen makes to get its ink going, then off to the next scene. */
private val Loops: InkPath.() -> Unit = {
    moveTo(26f, 304f)
    var x = 26f
    repeat(3) {
        curveTo(x + 34f, 296f, x + 54f, 238f, x + 34f, 236f)
        curveTo(x + 14f, 234f, x + 18f, 304f, x + 48f, 304f)
        x += 48f
    }
    easeTo(SHEET_WIDTH, TO_LIBRARY)
    leave(TO_LIBRARY)
}

/** A great opening, written a word at a time. Tap it for the next. */
@Composable
internal fun FirstLineScene(frame: SceneFrame, words: SceneWords, active: Boolean) = frame.Scene(words) {
    val glow = LocalGlow.current
    val ink = rememberInk(active, startDelay = 900L)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val next = stringResource(R.string.onboarding_firstline_tap)

    frame.InkLine({ ink.value }, Loops)
    Box(
        Modifier
            .offset(x = frame.x(20f), y = frame.y(6f))
            .size(frame.columnWidth - 40.dp, frame.y(218f))
            .glowClickable(onClickLabel = next, pressedScale = 0.98f) { index = (index + 1) % Openings.size }
    ) {
        key(index) { WrittenLine(frame, Openings[index], active) }
    }
    Text(
        text = next,
        style = glowStyle(16.sp, 22.sp, FontWeight.Medium),
        color = glow.text,
        modifier = Modifier.offset(x = frame.x(20f), y = frame.y(342f)).width(frame.columnWidth - 40.dp)
    )
    frame.Feather({ ink.value }, Loops, waits = true)
}

/** The line, each word fading in after the one before it, then who wrote it. */
@Composable
private fun WrittenLine(frame: SceneFrame, opening: Opening, active: Boolean) {
    val color = LocalGlow.current.text
    val words = remember(opening) { opening.line.split(" ") }
    val total = words.size * WORD_STEP_MS + WORD_FADE_MS
    val elapsed = remember(opening) { Animatable(0f) }
    LaunchedEffect(opening, active) {
        if (active && elapsed.value < total) {
            delay(250)
            elapsed.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
        }
    }
    // A short line is written large
    val size = frame.size(if (opening.line.length <= 20) 64f else if (opening.line.length <= 60) 40f else 29f).asText()
    val small = frame.size(18f).asText()
    val now = elapsed.value
    fun shown(i: Int) = ((now - i * WORD_STEP_MS) / WORD_FADE_MS).coerceIn(0f, 1f)
    Column {
        Text(
            text = buildAnnotatedString {
                words.forEachIndexed { i, word ->
                    // Words not written yet keep their place, so the line never moves about
                    withStyle(SpanStyle(color = color.copy(alpha = shown(i)))) { append(if (i == 0) word else " $word") }
                }
            },
            style = glowStyle(size, size * 1.14f, tracking = (-0.035).em)
        )
        Text(
            text = opening.source,
            style = glowStyle(small, small * 1.3f),
            color = color,
            modifier = Modifier.padding(top = frame.size(10f)).graphicsLayer { alpha = shown(words.size) }
        )
    }
}
