package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.SwapText
import com.yugentech.quill.ui.common.glow.glowStyle
import kotlinx.coroutines.delay

private const val WEEK_DAYS = 7

/** The climb through the week, as one curve: the days sit along it. */
private val Climb = listOf(Offset(44f, 352f), Offset(130f, 352f), Offset(226f, 284f), Offset(296f, 176f))

private fun climbAt(t: Float): Offset {
    val u = 1f - t
    return Climb[0] * (u * u * u) + Climb[1] * (3f * u * u * t) + Climb[2] * (3f * u * t * t) + Climb[3] * (t * t * t)
}

private val WeekLine: InkPath.() -> Unit = {
    enter(TO_HABIT)
    curveTo(64f, TO_HABIT, 0f, Climb[0].y, Climb[0].x, Climb[0].y)
    curveTo(Climb[1].x, Climb[1].y, Climb[2].x, Climb[2].y, Climb[3].x, Climb[3].y)
}

/** A week of reading: the line climbs from day to day, each is ticked off, and the feather comes to rest. */
@Composable
internal fun HabitScene(frame: SceneFrame, words: SceneWords, active: Boolean) = frame.Scene(words) {
    val glow = LocalGlow.current
    val haptic = LocalHapticFeedback.current
    val ink = rememberInk(active)
    var days by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(active) {
        if (!active || days == WEEK_DAYS) return@LaunchedEffect
        // Once the line has been round them all
        delay(2300)
        while (days < WEEK_DAYS) {
            days++
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            delay(150)
        }
    }

    frame.InkLine({ ink.value }, WeekLine)
    Row(Modifier.offset(x = frame.x(84f), y = frame.y(0f)).semantics(mergeDescendants = true) {}) {
        val big = frame.size(120f).asText()
        SwapText(
            text = "$days",
            style = glowStyle(big, big * 1.05f, FontWeight.Light, tracking = (-0.05).em),
            color = glow.text,
            modifier = Modifier.alignByBaseline()
        )
        Text(
            text = stringResource(R.string.onboarding_day_streak),
            style = glowStyle(22.sp, 28.sp, tracking = (-0.02).em),
            color = glow.text,
            modifier = Modifier.padding(start = 10.dp).alignByBaseline()
        )
    }
    repeat(WEEK_DAYS) { i ->
        val at = climbAt(i / (WEEK_DAYS - 1f))
        ReadingDay(
            done = i < days,
            isToday = i == WEEK_DAYS - 1,
            radius = frame.size(if (i == WEEK_DAYS - 1) 25f else 18f),
            modifier = { radius ->
                Modifier
                    .offset(x = frame.x(at.x) - radius, y = frame.y(at.y) - radius)
                    // The climb is the second half of the line
                    .onInk({ ink.value }, 0.44f + 0.44f * i / (WEEK_DAYS - 1))
            }
        )
    }
    frame.Feather({ ink.value }, WeekLine, rests = true)
}

@Composable
private fun ReadingDay(done: Boolean, isToday: Boolean, radius: Dp, modifier: (Dp) -> Modifier) {
    val glow = LocalGlow.current
    val pop by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "day")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier(radius).size(radius * 2).background(glow.listPanel, CircleShape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                }
                .background(if (isToday) glow.accent else glow.selected, CircleShape)
        ) {
            // The feather's nib is on today's
            if (!isToday) {
                Icon(GlowIcons.Check, contentDescription = null, tint = glow.onSelected, modifier = Modifier.size(radius))
            }
        }
    }
}
