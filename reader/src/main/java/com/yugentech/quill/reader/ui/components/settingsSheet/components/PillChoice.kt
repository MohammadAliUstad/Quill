package com.yugentech.quill.reader.ui.components.settingsSheet.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** One choice out of [count], side by side in a pill with the chosen one filled. */
@Composable
fun PillChoice(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    option: @Composable (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHighest, CircleShape)
            .padding(4.dp)
            .selectableGroup()
    ) {
        repeat(count) { index ->
            val isSelected = index == selectedIndex
            val fill by animateColorAsState(
                if (isSelected) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f),
                label = "pillFill"
            )
            val ink: Color = if (isSelected) colors.onPrimaryContainer else colors.onSurface
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .selectable(selected = isSelected, role = Role.RadioButton) {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        onSelect(index)
                    }
            ) {
                CompositionLocalProvider(LocalContentColor provides ink) { option(index) }
            }
        }
    }
}
