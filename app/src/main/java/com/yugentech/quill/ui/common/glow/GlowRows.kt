package com.yugentech.quill.ui.common.glow

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A list panel with a large title, for rows of settings. */
@Composable
fun GlowSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val glow = LocalGlow.current
    Column(
        modifier
            .glowPanel(glow.listPanel, top = 8.dp)
            .padding(12.dp)
    ) {
        GlowPanelTitle(title, Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp))
        content()
    }
}

/** The hairline between two rows. */
@Composable
fun GlowRowLine() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(LocalGlow.current.line))
}

/** A row's two lines: what it is, and what it does or is set to. */
@Composable
fun GlowRowText(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Column(modifier) {
        Text(title, style = glowStyle(18.sp, 24.sp, FontWeight.Medium), color = glow.text)
        Text(subtitle, style = glowStyle(15.sp, 20.sp), color = glow.muted)
    }
}

/** A row that opens something. */
@Composable
fun GlowRow(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .glowClickable(pressedScale = 0.98f, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        GlowRowText(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Icon(GlowIcons.Next, contentDescription = null, tint = LocalGlow.current.muted, modifier = Modifier.size(20.dp))
    }
}

/**
 * A row with a switch. Tapping anywhere flips it, unless the row has something of its own to open
 * ([onClick]): then only the switch flips it.
 */
@Composable
fun GlowSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val source = remember { MutableInteractionSource() }
    val on = checked && enabled
    fun Modifier.flips() = toggleable(
        value = on,
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = onCheckedChange
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .then(
                if (onClick != null) Modifier.glowClickable(enabled = enabled, pressedScale = 0.98f, onClick = onClick)
                else Modifier.flips()
            )
            .heightIn(min = 68.dp)
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
    ) {
        GlowRowText(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = if (onClick == null) Modifier
            else Modifier.flips().semantics { contentDescription = title }.heightIn(min = 48.dp)
        ) {
            SwitchTrack(on)
        }
    }
}

/** The switch itself; [height] sets its thumb. */
@Composable
private fun SwitchTrack(on: Boolean, width: Dp = 60.dp, height: Dp = 34.dp) {
    val glow = LocalGlow.current
    val track by animateColorAsState(if (on) glow.accent else glow.tile, label = "switchTrack")
    val thumb by animateColorAsState(if (on) glow.onAccent else glow.muted, label = "switchThumb")
    val slide by animateFloatAsState(
        targetValue = if (on) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 700f),
        label = "switchSlide"
    )
    val thumbSize = height - 8.dp
    Box(Modifier.size(width, height).background(track, CircleShape).padding(4.dp)) {
        Box(
            Modifier
                .graphicsLayer { translationX = slide * (width - height).toPx() }
                .size(thumbSize)
                .background(thumb, CircleShape)
        )
    }
}
