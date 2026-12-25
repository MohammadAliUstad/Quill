package com.yugentech.quill.reader.ui.components.settingsSheet.components

import com.yugentech.quill.reader.ui.common.rememberBookFont
import com.yugentech.quill.reader.ui.common.LITERATA_ASSET
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val CardShape = RoundedCornerShape(22.dp)

/** A page colour, as a small page set in it. */
@Composable
fun ThemeOption(
    modifier: Modifier = Modifier,
    color: Color,
    textColor: Color,
    label: String,
    isSelected: Boolean,
    useLightBorder: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .selectable(selected = isSelected, role = Role.RadioButton) {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            }
            .padding(bottom = 4.dp)
    ) {
        val borderColor = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else if (useLightBorder) {
            Color.White.copy(alpha = 0.3f)
        } else {
            Color.Black.copy(alpha = 0.15f)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(CardShape)
                .background(color)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = borderColor,
                    shape = CardShape
                )
        ) {
            Text(
                text = "Aa",
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = rememberBookFont(LITERATA_ASSET),
                color = textColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}