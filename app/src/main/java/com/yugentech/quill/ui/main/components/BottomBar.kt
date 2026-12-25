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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ripple
import androidx.compose.runtime.LaunchedEffect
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
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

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

/** How thin the drop behind the open tab gets when stretched, and how fat when squeezed. */
private const val DropThinnest = 0.7f
private const val DropFattest = 1.1f

/** How far past the first and last tab the drop can swing before the dock's end stops it. */
private val DropOvershoot = 4.dp

/** The drop's front edge runs ahead and its back edge catches up, which is what stretches it. */
private val DropFrontSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 700f)
private val DropBackSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 240f)

/** How far the + button shrinks while pressed. */
private const val PressedScale = 0.9f

/**
 * A floating pill dock of glass over the page ([LocalGlassSource]), as in Sessions and Hajime: each
 * tab is just its animated icon, and the selected one also spells out its name, in a drop of tinted
 * glass that flows from tab to tab ([LiquidTabs]).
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
            LiquidTabs(
                selectedIndex = tabs.indexOf(currentTab),
                isVertical = false,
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
            LiquidTabs(
                selectedIndex = tabs.indexOf(currentTab),
                isVertical = true,
                modifier = Modifier.padding(vertical = DockPadding)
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

/**
 * The dock's tabs in a line, over one drop of tinted glass that marks the open one. When another
 * tab opens the drop flows over to it: it stretches out across the tabs between, thinner the longer
 * it gets, then gathers itself there with a small wobble.
 *
 * The drop is measured along with the tabs, from where they are in that same frame, so it stays on
 * them while a name slides out. [tabs] must each be a single element.
 */
@Composable
private fun LiquidTabs(
    selectedIndex: Int,
    isVertical: Boolean,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit
) {
    // Both edges are positions along the tabs: 1.5 is halfway between the second and the third
    val transition = updateTransition(selectedIndex, label = "dockDrop")
    val startEdge = transition.animateFloat(
        transitionSpec = { if (targetState < initialState) DropFrontSpring else DropBackSpring },
        label = "dockDropStart"
    ) { it.toFloat() }
    val endEdge = transition.animateFloat(
        transitionSpec = { if (targetState > initialState) DropFrontSpring else DropBackSpring },
        label = "dockDropEnd"
    ) { it.toFloat() }

    val drop: @Composable () -> Unit = {
        // Glass of its own on the dock's, in the theme's colour
        Box(
            Modifier.glass(
                source = LocalGlassSource.current,
                shape = CircleShape,
                tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                refractionHeight = 14.dp,
                refractionAmount = 22.dp,
                castShadow = false
            )
        )
    }

    Layout(contents = listOf(drop, tabs), modifier = modifier) { (dropMeasurables, tabMeasurables), constraints ->
        val placeables = tabMeasurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val lengths = placeables.map { if (isVertical) it.height else it.width }
        val gap = TabGap.roundToPx()
        val starts = lengths.runningFold(0) { start, length -> start + length + gap }.dropLast(1)
        val length = starts.last() + lengths.last()
        val thickness = placeables.maxOf { if (isVertical) it.width else it.height }

        // Along the tabs, held in by the dock's ends
        val overshoot = DropOvershoot.toPx()
        val dropStart = alongTabs(startEdge.value, lengths.size) { starts[it].toFloat() }
            .coerceIn(-overshoot, length.toFloat())
        val restLength = alongTabs((startEdge.value + endEdge.value) / 2f, lengths.size) { lengths[it].toFloat() }
        val dropEnd = alongTabs(endEdge.value, lengths.size) { (starts[it] + lengths[it]).toFloat() }
            .coerceAtMost(length + overshoot)
            .coerceAtLeast(dropStart + restLength * DropThinnest)

        // Across them, it keeps its volume: longer is thinner, shorter is fatter
        val dropLength = dropEnd - dropStart
        val dropThickness = thickness * sqrt(restLength / dropLength).coerceIn(DropThinnest, DropFattest)
        val along = dropLength.roundToInt()
        val across = dropThickness.roundToInt()
        val dropPlaceable = dropMeasurables.single().measure(
            if (isVertical) Constraints.fixed(across, along) else Constraints.fixed(along, across)
        )

        layout(
            width = if (isVertical) thickness else length,
            height = if (isVertical) length else thickness
        ) {
            // First, so that it's under the tabs
            val dropAcross = (thickness - across) / 2
            if (isVertical) dropPlaceable.placeRelative(dropAcross, dropStart.roundToInt())
            else dropPlaceable.placeRelative(dropStart.roundToInt(), dropAcross)

            placeables.forEachIndexed { i, tab ->
                if (isVertical) tab.placeRelative((thickness - tab.width) / 2, starts[i])
                else tab.placeRelative(starts[i], (thickness - tab.height) / 2)
            }
        }
    }
}

/**
 * What [valueAt] gives for the tabs either side of [position], blended. A little past the first or
 * last of [count] tabs, it carries on in the same direction.
 */
private inline fun alongTabs(position: Float, count: Int, valueAt: (Int) -> Float): Float {
    if (count < 2) return valueAt(0)
    val before = floor(position).toInt().coerceIn(0, count - 2)
    return lerp(valueAt(before), valueAt(before + 1), position - before)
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
            // No ripple: the drop flowing over is the feedback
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
                QuillTab.Library -> AnimatedNavIcon(selected = isSelected, avdRes = R.drawable.avd_library_enter)
                QuillTab.Discover -> AnimatedNavIcon(selected = isSelected, avdRes = R.drawable.avd_discover_enter)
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
 * The + beside the dock: a plain circle of the same clear glass, a little smaller than it, with the
 * + in the colour of the tabs that aren't open. While books are importing a spinner takes its place,
 * and it can't be pressed again. Pressed, it shrinks a touch under the ripple.
 */
@Composable
private fun ImportButton(
    isImporting: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.import_books)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "importPressScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ImportButtonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glass(LocalGlassSource.current, CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.onSurfaceVariant),
                enabled = !isImporting,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description }
    ) {
        Crossfade(targetState = isImporting, label = "importIcon") { importing ->
            if (importing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(TabIconSize),
                    color = colors.onSurfaceVariant,
                    strokeWidth = 2.5.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant
                )
            }
        }
    }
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
