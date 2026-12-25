package com.yugentech.quill.ui.common.glow

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.ui.common.components.pressScale
import com.yugentech.theme.layout.isCompactHeight

/** The panels' corners, and the gap between a panel and the screen's edge. */
val GlowPanelShape = RoundedCornerShape(40.dp)
val GlowPanelInset: Dp = 8.dp

/** On tablets, the screens' content keeps to a column this wide. */
val GlowMaxWidth: Dp = 560.dp

/** How tall the main buttons are: a little less on a phone on its side, where height is short. */
val GlowButtonHeight: Dp
    @Composable get() = if (isCompactHeight()) 54.dp else 64.dp

/** A tap that answers by shrinking a touch, with no ripple. Put it before the background. */
fun Modifier.glowClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    pressScale(source, pressedScale).clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = role,
        onClickLabel = onClickLabel,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        }
    )
}

/** A round icon button. [surface] is what it's made of: a plain disc of [container], or glass. */
@Composable
fun GlowCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = LocalGlow.current.tile,
    content: Color = LocalGlow.current.text,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    surface: Modifier = Modifier.background(container, CircleShape)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .glowClickable(enabled = enabled, onClick = onClick)
            .size(size)
            .then(surface)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(20.dp))
    }
}

/** A wide button with an icon and a label. */
@Composable
fun GlowAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = LocalGlow.current.tile
) {
    val glow = LocalGlow.current
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .glowClickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .background(container, CircleShape)
            .padding(horizontal = 16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = glow.text, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = glowStyle(17.sp, 22.sp, FontWeight.Medium),
            color = glow.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The screen's main action: one solid button, its label at the start and [icon], for what it does,
 * at the end. When it isn't [enabled] it goes quiet, with a lock. [container] and [content] are its
 * colours when it can be pressed.
 */
@Composable
fun GlowStartButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = GlowIcons.Forward,
    enabled: Boolean = true,
    container: Color = LocalGlow.current.selected,
    content: Color = LocalGlow.current.onSelected
) {
    val glow = LocalGlow.current
    val fill by animateColorAsState(if (enabled) container else glow.tile, tween(220), label = "mainButtonFill")
    val ink by animateColorAsState(if (enabled) content else glow.muted, tween(220), label = "mainButtonInk")
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .glowClickable(enabled = enabled, pressedScale = 0.97f, onClick = onClick)
            .heightIn(min = GlowButtonHeight)
            .background(fill, MainButtonShape)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        SwapText(
            text = label,
            style = glowStyle(18.sp, 24.sp, FontWeight.Medium),
            color = ink,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (enabled) icon else GlowIcons.Lock,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** The quieter choice, under the main button and the same size. */
@Composable
fun GlowSecondButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = LocalGlow.current.tile,
    content: Color = LocalGlow.current.text
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .glowClickable(enabled = enabled, pressedScale = 0.97f, onClick = onClick)
            .heightIn(min = GlowButtonHeight)
            .background(container, MainButtonShape)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(label, style = glowStyle(18.sp, 24.sp, FontWeight.Medium), color = content)
    }
}

/** Rounded to sit neatly in a panel's corners. */
private val MainButtonShape = RoundedCornerShape(28.dp)
