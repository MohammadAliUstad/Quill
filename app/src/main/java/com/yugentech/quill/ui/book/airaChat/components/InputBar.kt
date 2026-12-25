package com.yugentech.quill.ui.book.airaChat.components

import com.yugentech.theme.glass.LocalGlassSource
import com.yugentech.theme.glass.glassTint
import com.yugentech.theme.glass.glass
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import com.yugentech.theme.layout.readableSidePadding
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.yugentech.theme.effects.airaBeam
import com.yugentech.theme.tokens.dimensions.AppAnimations
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InputBar(
    modifier: Modifier = Modifier,
    inputText: String,
    onInputChange: (String) -> Unit,
    isEnabled: Boolean,
    isStreaming: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val fadeThrough = AppAnimations.Transitions.rememberExpressiveFadeThrough()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = WindowInsets.isImeVisible
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isImeVisible) {
        if (!isImeVisible) focusManager.clearFocus()
    }

    // The same widths as the reader's peek bar input: 24dp in from each side with the keyboard
    // closed, widening to 8dp as it opens
    val collapsedHPadding = 24.dp
    val expandedHPadding = 8.dp
    val collapsedVPadding = 0.dp
    val expandedVPadding = 4.dp

    val kbFraction = (imeBottom / 300.dp).coerceIn(0f, 1f)

    val horizontalPadding = lerp(collapsedHPadding, expandedHPadding, kbFraction)
    val verticalPadding = lerp(collapsedVPadding, expandedVPadding, kbFraction)

    val canSend = inputText.isNotBlank() && isEnabled
    val surfaceColor = MaterialTheme.colorScheme.surface

    val buttonContainerColor by animateColorAsState(
        targetValue = when {
            isStreaming -> MaterialTheme.colorScheme.secondaryContainer
            canSend -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "buttonContainerColor"
    )
    val buttonContentColor by animateColorAsState(
        targetValue = when {
            isStreaming -> MaterialTheme.colorScheme.onSecondaryContainer
            canSend -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "buttonContentColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.15f to surfaceColor.copy(alpha = 0.1f),
                        0.35f to surfaceColor.copy(alpha = 0.4f),
                        0.55f to surfaceColor.copy(alpha = 0.7f),
                        0.75f to surfaceColor.copy(alpha = 0.9f),
                        1.00f to surfaceColor
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(horizontal = readableSidePadding(horizontalPadding), vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextField(
                value = inputText,
                onValueChange = { onInputChange(it) },
                enabled = isEnabled,
                placeholder = {
                    Text(
                        text = if (isEnabled) stringResource(R.string.aira_input_hint) else stringResource(R.string.aira_thinking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .offset(y = (-2).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✦",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                },
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(buttonContainerColor)
                            .clickable(enabled = canSend || isStreaming) {
                                if (isStreaming) {
                                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    onStop()
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onSend()
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isStreaming,
                            transitionSpec = { fadeThrough() },
                            label = "SendStopIcon"
                        ) { streaming ->
                            Icon(
                                imageVector = if (streaming) Icons.Default.Stop else Icons.Default.ArrowUpward,
                                contentDescription = if (streaming) stringResource(R.string.stop) else stringResource(R.string.send),
                                tint = buttonContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    // A light circles the field while Aira is answering (loading and streaming)
                    .airaBeam(active = isStreaming)
                    .glass(
                        source = LocalGlassSource.current,
                        shape = CircleShape,
                        // Denser than the dock: there's text to read on it
                        tint = glassTint().copy(alpha = 0.66f),
                        blurRadius = 8.dp
                    )
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused },
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                maxLines = 5,
                minLines = 1,
            )
        }
    }
}
