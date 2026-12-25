package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowStyle
import kotlinx.coroutines.delay

private const val PORTRAIT_X = 100f
private const val PORTRAIT_Y = 76f
private const val PORTRAIT_RADIUS = 56f

/** Aira's reply arrives this many words at a time, this far apart, each group fading in. */
private const val WORDS_PER_GROUP = 3
private const val GROUP_STEP_MS = 110
private const val GROUP_FADE_MS = 250

/** Up from behind the conversation, once round Aira, and away. */
private val RoundAira: InkPath.() -> Unit = {
    enter(TO_AIRA)
    around(PORTRAIT_X, PORTRAIT_Y, PORTRAIT_RADIUS + 9f)
    easeTo(SHEET_WIDTH, TO_HABIT)
    leave(TO_HABIT)
}

/**
 * Aira, ringed by the line, and a question she answers without giving anything away. It plays once;
 * coming back to the scene shows it finished.
 */
@Composable
internal fun AiraScene(frame: SceneFrame, words: SceneWords, active: Boolean) = frame.Scene(words) {
    val glow = LocalGlow.current
    val ink = rememberInk(active)
    var played by rememberSaveable { mutableStateOf(false) }
    var asked by remember { mutableStateOf(played) }
    var thinking by remember { mutableStateOf(false) }
    val reply = stringResource(R.string.onboarding_aira_reply)
    val groups = remember(reply) { reply.split(" ").chunked(WORDS_PER_GROUP) { it.joinToString(" ") } }
    val replyMs = groups.size * GROUP_STEP_MS + GROUP_FADE_MS
    val replied = remember(reply) { Animatable(if (played) replyMs.toFloat() else 0f) }
    LaunchedEffect(active) {
        if (!active || played) return@LaunchedEffect
        delay(900)
        asked = true
        delay(500)
        thinking = true
        delay(1000)
        thinking = false
        replied.animateTo(replyMs.toFloat(), tween(replyMs, easing = LinearEasing))
        played = true
    }
    val questionIn by animateFloatAsState(if (asked) 1f else 0f, tween(280), label = "question")
    val dotsIn by animateFloatAsState(if (thinking) 1f else 0f, tween(if (thinking) 250 else 150), label = "thinking")

    frame.InkLine({ ink.value }, RoundAira)

    val radius = frame.size(PORTRAIT_RADIUS)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .offset(x = frame.x(PORTRAIT_X) - radius, y = frame.y(PORTRAIT_Y) - radius)
            .size(radius * 2)
            .clip(CircleShape)
            .background(glow.listPanel)
    ) {
        // The drawing is taller than the circle, so it's drawn larger and moved down
        Image(
            painter = painterResource(R.drawable.psmile_calm),
            contentDescription = "Aira",
            modifier = Modifier.offset(x = radius * -0.025f, y = radius * 0.2f).requiredSize(radius * 2.25f)
        )
    }

    // How far into the book she's allowed to talk about
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .offset(x = frame.x(184f), y = frame.y(66f))
            .widthIn(max = frame.columnWidth - (frame.x(184f) - frame.left) - 12.dp)
            .onInk({ ink.value }, 0.6f)
            .background(glow.onGlow, RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(GlowIcons.Lock, contentDescription = null, tint = glow.text, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.onboarding_aira_lock),
            style = glowStyle(14.sp, 19.sp, FontWeight.Medium),
            color = glow.text
        )
    }

    // Everything has its place from the start, just unseen, so nothing moves as it plays
    val textSize = frame.size(18f).asText()
    val textStyle = glowStyle(textSize, textSize * 1.36f)
    Column(
        verticalArrangement = Arrangement.spacedBy(frame.size(12f)),
        modifier = Modifier
            .offset(x = frame.x(8f), y = frame.y(164f))
            .width(frame.columnWidth - (frame.x(8f) - frame.left) * 2)
            .background(glow.listPanel, RoundedCornerShape(32.dp))
            .padding(horizontal = 16.dp, vertical = frame.size(18f))
    ) {
        Text(
            text = stringResource(R.string.onboarding_aira_question),
            style = textStyle,
            color = glow.onAccent,
            modifier = Modifier
                .align(Alignment.End)
                .padding(start = 32.dp)
                .graphicsLayer {
                    alpha = questionIn
                    translationY = (1f - questionIn) * 12.dp.toPx()
                }
                .background(glow.accent, QuestionShape)
                .padding(horizontal = 16.dp, vertical = 9.dp)
        )
        Box(Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = buildAnnotatedString {
                    groups.forEachIndexed { i, group ->
                        val shown = ((replied.value - i * GROUP_STEP_MS) / GROUP_FADE_MS).coerceIn(0f, 1f)
                        withStyle(SpanStyle(color = glow.text.copy(alpha = shown))) { append(if (i == 0) group else " $group") }
                    }
                },
                style = textStyle
            )
            if (dotsIn > 0f) ThinkingDots(Modifier.padding(top = 6.dp).graphicsLayer { alpha = dotsIn })
        }
    }
    frame.Feather({ ink.value }, RoundAira)
}

private val QuestionShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 6.dp, bottomStart = 22.dp)

@Composable
private fun ThinkingDots(modifier: Modifier = Modifier) {
    val color = LocalGlow.current.text
    val pulse = rememberInfiniteTransition(label = "thinkingDots")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        repeat(3) { i ->
            val shown by pulse.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(i * 200)
                ),
                label = "dot$i"
            )
            Box(Modifier.graphicsLayer { alpha = shown }.size(8.dp).background(color, CircleShape))
        }
    }
}
