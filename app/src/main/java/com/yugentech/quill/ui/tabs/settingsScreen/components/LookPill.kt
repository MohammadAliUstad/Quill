package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.components.pressScale
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.theme.SLOW_FADE_MS
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode
import com.yugentech.theme.themeRevealExempt

private val LeftHalf = RoundedCornerShape(
    topStart = CornerSize(50),
    topEnd = CornerSize(10.dp),
    bottomEnd = CornerSize(10.dp),
    bottomStart = CornerSize(50)
)
private val RightHalf = RoundedCornerShape(
    topStart = CornerSize(10.dp),
    topEnd = CornerSize(50),
    bottomEnd = CornerSize(50),
    bottomStart = CornerSize(10.dp)
)

/**
 * How the app looks, as in Hajime: one pill in two halves. The left goes round System, Light and
 * Dark; the right turns AMOLED black on and off, which only means something while the app is dark.
 */
@Composable
internal fun LookPill(
    config: ThemeConfiguration,
    onChange: (ThemeConfiguration) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val dark = config.themeMode.isDark()
    val black = config.isAmoledMode && dark
    val (icon, label) = when (config.themeMode) {
        ThemeMode.SYSTEM -> GlowIcons.System to stringResource(R.string.system)
        ThemeMode.LIGHT -> GlowIcons.Light to stringResource(R.string.light)
        ThemeMode.DARK -> GlowIcons.Dark to stringResource(R.string.dark)
    }
    val next = when (config.themeMode) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
    }
    // Out of the theme change's fade: the icon and label roll to the new look instead of fading
    // with the screen, and the colours ease over with it.
    Row(
        modifier = modifier.themeRevealExempt(background = colors.surface),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PillHalf(
            icon = icon,
            label = label,
            name = stringResource(R.string.app_look),
            state = label,
            shape = LeftHalf,
            fill = colors.surfaceContainer,
            ink = colors.onSurface,
            onClick = { onChange(config.copy(themeMode = next)) },
            modifier = Modifier.weight(1f)
        )
        PillHalf(
            icon = GlowIcons.Black,
            label = stringResource(R.string.amoled),
            name = stringResource(R.string.amoled_title),
            state = stringResource(if (black) R.string.state_on else R.string.state_off),
            shape = RightHalf,
            fill = if (black) colors.onSurface else colors.surfaceContainer,
            ink = if (black) colors.surface else colors.onSurface,
            enabled = dark,
            onClick = { onChange(config.copy(isAmoledMode = !config.isAmoledMode)) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PillHalf(
    icon: ImageVector,
    label: String,
    /** What a screen reader calls it, and how it's set. */
    name: String,
    state: String,
    shape: Shape,
    fill: Color,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val withScreen = tween<Color>(SLOW_FADE_MS, easing = FastOutSlowInEasing)
    val shownFill by animateColorAsState(fill, withScreen, label = "lookFill")
    val shownAlpha by animateFloatAsState(if (enabled) 1f else 0.45f, label = "lookAlpha")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressScale(source, 0.95f)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = name
                stateDescription = state
            }
            .alpha(shownAlpha)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().height(68.dp).clip(shape).background(shownFill)
        ) {
            AnimatedContent(
                targetState = Inked(icon, ink),
                transitionSpec = { if (recolours()) recolour() else roll(travel = 0.5f) },
                contentAlignment = Alignment.Center,
                label = "lookIcon",
                modifier = Modifier.fillMaxSize()
            ) { shown ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(shown.what, contentDescription = null, tint = shown.ink, modifier = Modifier.size(26.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        AnimatedContent(
            targetState = Inked(label, MaterialTheme.colorScheme.onSurface),
            transitionSpec = { if (recolours()) recolour() else roll(lag = LABEL_LAG_MS) },
            contentAlignment = Alignment.Center,
            label = "lookLabel",
            // Read out already as the half's state. Clipped to its line so the words roll in and out of view.
            modifier = Modifier.fillMaxWidth().clipToBounds().clearAndSetSemantics {}
        ) { shown ->
            Text(
                shown.what,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                ),
                color = shown.ink,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private data class Inked<T>(val what: T, val ink: Color)

/** Whether only the colour is changing. */
private fun <T> AnimatedContentTransitionScope<Inked<T>>.recolours(): Boolean = initialState.what == targetState.what

private fun recolour(): ContentTransform = ContentTransform(
    targetContentEnter = EnterTransition.None,
    initialContentExit = fadeOut(tween(SLOW_FADE_MS, easing = FastOutSlowInEasing)),
    targetContentZIndex = -1f,
    sizeTransform = null
)

private const val ROLL_DELAY_MS = 160

private const val ROLL_MS = SLOW_FADE_MS - ROLL_DELAY_MS

private const val LABEL_LAG_MS = 40

/**
 * The new one rises in from below as the old slides up and out. It starts just after the screen begins
 * to fade ([lag] later still, to follow something else) and settles as the fade ends, so the new look
 * and the new name arrive together.
 */
private fun <T> AnimatedContentTransitionScope<T>.roll(lag: Int = 0, travel: Float = 1f): ContentTransform {
    val delay = ROLL_DELAY_MS + lag
    val duration = ROLL_MS - lag
    val enter = slideInVertically(tween(duration, delay, FastOutSlowInEasing)) { (it * travel).toInt() } +
        fadeIn(tween(duration / 2, delay + duration / 4))
    val exit = slideOutVertically(tween(duration, delay, FastOutSlowInEasing)) { -(it * travel).toInt() } +
        fadeOut(tween(duration / 2, delay))
    return (enter togetherWith exit).using(null)
}
