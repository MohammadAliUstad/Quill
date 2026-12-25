package com.yugentech.quill.ui.access.onboarding.components

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowButtonHeight
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.GlowTwoPaneMaxWidth
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.theme.layout.isCompactHeight
import com.yugentech.theme.layout.isLandscape
import kotlinx.coroutines.launch

/** The onboarding's scenes, in order, and what each says at its top. */
private enum class Scene(@param:StringRes val title: Int, @param:StringRes val body: Int) {
    FirstLine(R.string.onboarding_firstline_title, R.string.onboarding_firstline_body),
    Library(R.string.onboarding_library_title, R.string.onboarding_library_body),
    Aira(R.string.onboarding_aira_title, R.string.onboarding_aira_body),
    Habit(R.string.onboarding_habit_title, R.string.onboarding_habit_body)
}

private val MaxColumnWidth = 480.dp

/** The drawing never gets shorter than this; a scene scrolls instead. */
private val MinSheetHeight = 270.dp
private val MaxSheetHeight = 540.dp

@Composable
internal fun OnboardingContent(onFinish: () -> Unit, finishLabel: String) {
    val scenes = Scene.entries
    val words = scenes.map { SceneWords(stringResource(it.title), stringResource(it.body)) }
    val pager = rememberPagerState { scenes.size }
    val scope = rememberCoroutineScope()
    val onLast = pager.currentPage == scenes.lastIndex

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    val landscape = isLandscape()
    val buttons: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
        ) {
            AnimatedVisibility(
                visible = pager.currentPage > 0,
                // clip = false: the slot widens without slicing the button.
                enter = expandHorizontally(tween(300, easing = FastOutSlowInEasing), clip = false) +
                    scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.7f) +
                    fadeIn(tween(300)),
                exit = shrinkHorizontally(tween(300, easing = FastOutSlowInEasing), clip = false) +
                    scaleOut(tween(200), targetScale = 0.7f) +
                    fadeOut(tween(150))
            ) {
                BackButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            GlowStartButton(
                label = if (onLast) finishLabel else stringResource(R.string.onboarding_continue),
                icon = if (onLast) GlowIcons.Check else GlowIcons.Forward,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (onLast) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
    ) {
        TopBar(
            pager = pager,
            count = scenes.size,
            canSkip = !onLast,
            onSkip = onFinish
        )

        BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f).fillMaxWidth()) {
            val frame = rememberSceneFrame(words, maxWidth, maxHeight, landscape)
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val active = pager.currentPage == page
                when (scenes[page]) {
                    Scene.FirstLine -> FirstLineScene(frame, words[page], active)
                    Scene.Library -> LibraryScene(frame, words[page], active)
                    Scene.Aira -> AiraScene(frame, words[page], active)
                    Scene.Habit -> HabitScene(frame, words[page], active)
                }
            }
            if (landscape) {
                Box(Modifier.align(Alignment.BottomCenter).widthIn(max = GlowTwoPaneMaxWidth).fillMaxWidth()) {
                    buttons(Modifier.fillMaxWidth(0.5f))
                }
            }
        }
        if (!landscape) buttons(Modifier.widthIn(max = MaxColumnWidth))
    }
}

@Composable
private fun rememberSceneFrame(words: List<SceneWords>, width: Dp, height: Dp, split: Boolean): SceneFrame {
    val short = isCompactHeight()
    val titleSize = if (short) 28.sp else if (height < 600.dp) 34.sp else 42.sp
    val titleStyle = glowStyle(titleSize, titleSize * 1.05f, FontWeight.Light, tracking = (-0.045f).em)
    val bodyStyle = if (short) glowStyle(15.sp, 21.sp) else glowStyle(17.sp, 25.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val texts = words.map { it.title + it.body }
    return remember(texts, width, height, split, titleStyle, bodyStyle, density, measurer) {
        if (split) {
            val half = minOf(width, GlowTwoPaneMaxWidth) / 2
            val sheet = minOf(half, MaxColumnWidth)
            return@remember SceneFrame(
                textHeight = 0.dp,
                sheetHeight = height.coerceIn(MinSheetHeight, MaxSheetHeight),
                columnWidth = sheet,
                left = (half - sheet) / 2,
                titleStyle = titleStyle,
                bodyStyle = bodyStyle,
                split = true
            )
        }
        val column = minOf(width, MaxColumnWidth)
        val text = with(density) {
            val constraints = Constraints(maxWidth = (column - 40.dp).roundToPx())
            words.maxOf { scene ->
                measurer.measure(scene.title, titleStyle, constraints = constraints).size.height +
                    measurer.measure(scene.body, bodyStyle, constraints = constraints).size.height
            }.toDp()
        } + TitleGap + 12.dp
        SceneFrame(
            textHeight = text,
            sheetHeight = (height - text).coerceIn(MinSheetHeight, MaxSheetHeight),
            columnWidth = column,
            left = (width - column) / 2,
            titleStyle = titleStyle,
            bodyStyle = bodyStyle
        )
    }
}

@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .glowClickable(onClick = onClick)
            .size(GlowButtonHeight)
            .background(glow.listPanel, RoundedCornerShape(28.dp))
    ) {
        Icon(GlowIcons.Back, contentDescription = stringResource(R.string.back), tint = glow.text, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun TopBar(pager: PagerState, count: Int, canSkip: Boolean, onSkip: () -> Unit) {
    val glow = LocalGlow.current
    val short = isCompactHeight()
    val skipAlpha by animateFloatAsState(if (canSkip) 1f else 0f, tween(200), label = "skip")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = if (isLandscape()) GlowTwoPaneMaxWidth else MaxColumnWidth)
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = if (short) 0.dp else 8.dp, bottom = if (short) 0.dp else 8.dp)
    ) {
        StoryBars(pager = pager, count = count, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(4.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .graphicsLayer { alpha = skipAlpha }
                .glowClickable(enabled = canSkip, onClick = onSkip)
                .height(48.dp)
                .padding(horizontal = 12.dp)
        ) {
            Text(stringResource(R.string.skip), style = glowStyle(16.sp, 22.sp, FontWeight.Medium), color = glow.text)
        }
    }
}

@Composable
private fun StoryBars(pager: PagerState, count: Int, modifier: Modifier = Modifier) {
    val fill = LocalGlow.current.text
    val track = fill.copy(alpha = 0.2f)
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(track)
                    .drawBehind {
                        val position = pager.currentPage + pager.currentPageOffsetFraction
                        val filled = (position + 1f - i).coerceIn(0f, 1f)
                        if (filled > 0f) {
                            drawRoundRect(
                                color = fill,
                                size = Size(size.width * filled, size.height),
                                cornerRadius = CornerRadius(size.height / 2f)
                            )
                        }
                    }
            )
        }
    }
}
