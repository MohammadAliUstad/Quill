package com.yugentech.quill.reader.ui.components.settingsSheet.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** A font to read in, shown in itself. */
@Composable
fun FontCard(
    label: String,
    fontFamily: FontFamily,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        },
        shape = RoundedCornerShape(24.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        modifier = Modifier.height(80.dp).widthIn(min = 84.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text("Aa", style = MaterialTheme.typography.headlineSmall, fontFamily = fontFamily)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
