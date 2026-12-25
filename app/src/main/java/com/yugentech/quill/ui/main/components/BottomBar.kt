package com.yugentech.quill.ui.main.components

import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import com.yugentech.theme.glass.LocalGlassSource
import com.yugentech.theme.glass.glass
import com.yugentech.theme.layout.barsAndCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ripple
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.annotation.RawRes
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toArgb
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import kotlinx.coroutines.delay
import androidx.graphics.shapes.Morph
import com.yugentech.quill.ui.common.components.BloomShapes
import com.yugentech.quill.ui.common.components.MorphShape
import kotlin.random.Random

/** Height of the dock. */
private val DockHeight: Dp = 64.dp

/** Size of the + button beside the dock: a little smaller than the dock, centred on it. */
private val ImportButtonSize: Dp = 56.dp

/** Height of each tab's capsule inside the dock. */
private val TabHeight = 48.dp

/** From the edges of the pill, and between its tabs. */
private val DockPadding = 8.dp
private val TabGap = 2.dp

/** Beside the icon of a tab that isn't open, and of the open one with its name out. */
private val TabPadding = 10.dp
private val OpenTabPadding = 14.dp
private val TabIconSize = 24.dp
private val TabNameGap = 8.dp

/** How long the + button holds each shape before morphing into the next, at rest and importing. */
private const val ShapeHoldMillis = 1_600L
private const val ShapeHoldImportingMillis = 300L

/** One full turn of the + button's shape, at rest and while books import. */
private const val TurnMillis = 12_000
private const val TurnImportingMillis = 2_400

/** How far the + button shrinks while pressed. */
private const val PressedScale = 0.9f

/**
 * A floating pill dock of glass over the page ([LocalGlassSource]), as in Sessions and Hajime: each
 * tab is just its animated icon, and the selected one grows into a filled capsule that also spells out its name.
 *
 * Beside it, apart, a round + button imports the reader's own books. It's an action, not a place,
 * so it sits outside the pill and never takes a selected state the way a tab would. While books
 * are importing it shows a spinner instead, and can't start a second import.
 */
@Composable
fun BottomBar(
    tabs: List<QuillTab>,
    currentTab: QuillTab,
    onTabSelected: (QuillTab) -> Unit,
    isImporting: Boolean,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val showLabel = fitsWithName(tabs)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .height(DockHeight)
                .glass(LocalGlassSource.current, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TabGap),
                modifier = Modifier.padding(horizontal = DockPadding)
            ) {
                tabs.forEach { tab ->
                    DockTab(
                        tab = tab,
                        isSelected = tab == currentTab,
                        showLabel = showLabel,
                        padding = TabPadding,
                        onClick = { if (tab != currentTab) onTabSelected(tab) }
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        ImportButton(
            isImporting = isImporting,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onImportClick()
            }
        )
    }
}

/**
 * Whether the dock has the width for the open tab's name, whichever tab that is: long names, large
 * text or a narrow phone can leave none, and then it's icons only throughout.
 */
@Composable
private fun fitsWithName(tabs: List<QuillTab>): Boolean {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    val titles = tabs.map { stringResource(it.title) }
    val density = LocalDensity.current
    val widestName = remember(titles, style, density) {
        with(density) { titles.maxOf { measurer.measure(it, style, maxLines = 1).size.width }.toDp() }
    }
    val openTab = OpenTabPadding * 2 + TabIconSize + TabNameGap + widestName
    val otherTabs = (TabPadding * 2 + TabIconSize + TabGap) * (tabs.size - 1)
    val dock = DockPadding * 2 + openTab + otherTabs + 8.dp + ImportButtonSize
    return dock + 8.dp <= LocalConfiguration.current.screenWidthDp.dp
}

/** What the side dock keeps from the edge of the window, and from the page. */
private val SideDockStartGap: Dp = 12.dp
private val SideDockEndGap: Dp = 4.dp

/** How much of the window's start the [SideBar] takes, beside whatever the system takes there. */
val SideBarWidth: Dp = SideDockStartGap + DockHeight + SideDockEndGap

/**
 * The [BottomBar] stood on end, for a window on its side: there the bottom dock would take a good
 * part of what little height there is, while the sides have room to spare. The tabs are icons only
 * (a name has no room to slide out sideways), with the + button under the pill.
 *
 * It floats over the start of the page, so a backdrop runs on underneath it; the pages keep their
 * content clear of it by [SideBarWidth].
 */
@Composable
fun SideBar(
    tabs: List<QuillTab>,
    currentTab: QuillTab,
    onTabSelected: (QuillTab) -> Unit,
    isImporting: Boolean,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(barsAndCutout().only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .padding(start = SideDockStartGap, end = SideDockEndGap),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(DockHeight)
                .glass(LocalGlassSource.current, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                tabs.forEach { tab ->
                    DockTab(
                        tab = tab,
                        isSelected = tab == currentTab,
                        showLabel = false,
                        onClick = { if (tab != currentTab) onTabSelected(tab) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        ImportButton(
            isImporting = isImporting,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onImportClick()
            }
        )
    }
}

/** One tab. Without [showLabel] it stays a round icon when selected, for the [SideBar]. */
@Composable
private fun DockTab(
    tab: QuillTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    showLabel: Boolean,
    padding: Dp = 12.dp
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        targetValue = if (isSelected) colors.primaryContainer else Color.Transparent,
        animationSpec = motion.fastEffectsSpec(),
        label = "dockTabContainer"
    )
    val content by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "dockTabContent"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (isSelected && showLabel) OpenTabPadding else padding,
        animationSpec = motion.fastSpatialSpec(),
        label = "dockTabPad"
    )
    val title = stringResource(tab.title)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(TabHeight)
            .clip(CircleShape)
            .background(container)
            // No ripple: the capsule growing is the feedback
            .selectable(
                selected = isSelected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { contentDescription = title }
            .padding(horizontal = horizontalPad)
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            when (tab) {
                QuillTab.Library -> AnimatedNavIcon(selected = isSelected, avdRes = R.drawable.anim_library_enter)
                QuillTab.Discover -> AnimatedNavIcon(selected = isSelected, avdRes = R.drawable.avd_explore_enter)
                QuillTab.Insights -> AnimatedNavIcon(selected = isSelected, avdRes = R.drawable.avd_insights_enter)
                // The cog from Sessions' dock, a Lottie rather than an animated vector
                QuillTab.Settings -> LottieNavIcon(selected = isSelected, animation = R.raw.settings)
            }
        }
        // The name slides out beside the icon on the selected tab only
        AnimatedVisibility(
            visible = isSelected && showLabel,
            enter = fadeIn(motion.fastEffectsSpec()) +
                expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.Start),
            exit = fadeOut(motion.fastEffectsSpec()) +
                shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.Start)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1,
                modifier = Modifier.padding(start = TabNameGap)
            )
        }
    }
}

/**
 * The + beside the dock, a little smaller than it, filled in the theme's primary colour. It's never
 * still: it holds one of [BloomShapes] for a moment, morphs straight into another (never the same
 * one twice in a row, never back through a circle), and turns slowly the whole time. While books
 * are importing it morphs and turns faster, which is its progress indicator, and can't be pressed
 * again. Pressed, it shrinks a touch under the ripple.
 */
@Composable
private fun ImportButton(
    isImporting: Boolean,
    onClick: () -> Unit
) {
    val description = stringResource(R.string.import_books)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentlyImporting by rememberUpdatedState(isImporting)

    // From one shape to the next. When a morph lands, the next one starts from where it ended, so
    // the outline carries on without a jump
    var fromShape by remember { mutableIntStateOf(Random.nextInt(BloomShapes.size)) }
    var toShape by remember { mutableIntStateOf(otherShapeThan(fromShape)) }
    val morphProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(if (currentlyImporting) ShapeHoldImportingMillis else ShapeHoldMillis)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = if (currentlyImporting) Spring.StiffnessMediumLow else Spring.StiffnessLow
                )
            )
            fromShape = toShape
            toShape = otherShapeThan(fromShape)
            morphProgress.snapTo(0f)
        }
    }
    val morph = remember(fromShape, toShape) { Morph(BloomShapes[fromShape], BloomShapes[toShape]) }

    // A steady turn, quicker while importing. Each change of pace carries on from the current
    // angle, so the shape never jumps
    val turn = remember { Animatable(0f) }
    LaunchedEffect(isImporting) {
        turn.snapTo(turn.value % 360f)
        val millis = if (isImporting) TurnImportingMillis else TurnMillis
        while (true) {
            turn.animateTo(
                targetValue = turn.value + 360f,
                animationSpec = tween(durationMillis = millis, easing = LinearEasing)
            )
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) PressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "importPressScale"
    )

    val shape = MorphShape(morph, morphProgress.value, turn.value)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ImportButtonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.onPrimary),
                enabled = !isImporting,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description }
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}

/** Any of [BloomShapes] but the one at [index]. */
private fun otherShapeThan(index: Int): Int {
    val next = Random.nextInt(BloomShapes.size - 1)
    return if (next >= index) next + 1 else next
}

@Composable
private fun AnimatedNavIcon(
    selected: Boolean,
    avdRes: Int
) {
    val image = AnimatedImageVector.animatedVectorResource(avdRes)
    Icon(
        painter = rememberAnimatedVectorPainter(
            animatedImageVector = image,
            atEnd = selected
        ),
        // The tab itself carries the name
        contentDescription = null
    )
}

/**
 * A Lottie tab icon, as in Sessions: plays once each time its tab is selected and finishes even
 * if the tab is left mid-play. Drawn in the tab's content colour, like the vector icons.
 */
@Composable
private fun LottieNavIcon(
    selected: Boolean,
    @RawRes animation: Int
) {
    var isPlaying by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        if (selected) isPlaying = true
    }

    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animation))
    val color = LocalContentColor.current.toArgb()
    val dynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(LottieProperty.COLOR, color, "**"),
        rememberLottieDynamicProperty(LottieProperty.STROKE_COLOR, color, "**")
    )

    LottieAnimation(
        composition = composition,
        isPlaying = isPlaying,
        iterations = 1,
        dynamicProperties = dynamicProperties,
        maintainOriginalImageBounds = true,
        modifier = Modifier.size(24.dp)
    )

    LaunchedEffect(isPlaying, composition) {
        val played = composition ?: return@LaunchedEffect
        if (isPlaying) {
            delay(played.duration.toLong())
            isPlaying = false
        }
    }
}
