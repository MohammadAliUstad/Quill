package com.yugentech.quill.reader.ui.components.settingsSheet.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val TrackHeight = 46.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSettingsSlider(
    label: String,
    value: Float,
    valueString: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
    activeSlider: String?,
    onDraggingChanged: (String, Boolean) -> Unit,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isDragged) {
        onDraggingChanged(label, isDragged)
    }

    val isAnyDragging = activeSlider != null
    val isThisActive = activeSlider == label

    val alpha by animateFloatAsState(
        targetValue = if (isAnyDragging && !isThisActive) 0f else 1f,
        label = "sliderAlpha"
    )

    val bgColor by animateColorAsState(
        targetValue = if (isThisActive) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        label = "sliderBg"
    )

    val horizontalPadding by animateDpAsState(
        targetValue = if (isThisActive) 16.dp else 0.dp,
        label = "sliderHorizontalPadding"
    )

    // Track the last "rounded" value that triggered a haptic to prevent double-firing
    // when the raw float jitters around the step boundary.
    var lastHapticStep by remember { mutableFloatStateOf(-1f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(28.dp))
            .background(bgColor)
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
            .padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueString,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                value = value,
                onValueChange = { newValue ->
                    val range = valueRange.endInclusive - valueRange.start
                    val currentStep = if (steps > 0 && range > 0) {
                        // Stepped slider: Calculate discrete step index (0 to steps+1)
                        // This ensures we only tick when we move to a NEW step.
                        ((newValue - valueRange.start) / range * (steps + 1)).roundToInt().toFloat()
                    } else {
                        // Continuous slider: Trigger tick every 10% movement
                        (newValue * 10).roundToInt().toFloat()
                    }

                    if (currentStep != lastHapticStep) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        lastHapticStep = currentStep
                    }
                    onValueChange(newValue)
                },
                valueRange = valueRange,
                steps = steps,
                interactionSource = interactionSource,
                // The filled part of the track is the handle
                thumb = { Spacer(Modifier.size(1.dp)) },
                track = { state ->
                    val span = valueRange.endInclusive - valueRange.start
                    val fraction = if (span > 0f) ((state.value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TrackHeight)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    // Never less than a circle, so there's always something to hold
                                    .width(TrackHeight + (maxWidth - TrackHeight) * fraction)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                    .padding(end = 14.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(width = 4.dp, height = 20.dp)
                                        .background(MaterialTheme.colorScheme.onPrimaryContainer, CircleShape)
                                )
                            }
                        }
                        if (leadingContent != null) {
                            Box(Modifier.align(Alignment.CenterStart).padding(start = 18.dp)) { leadingContent() }
                        }
                        if (trailingContent != null) {
                            Box(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp)) { trailingContent() }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
