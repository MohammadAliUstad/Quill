package com.yugentech.theme.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.theme.glass.LocalGlassSource
import com.yugentech.theme.glass.glass
import com.yugentech.theme.glass.glassTint
import kotlinx.coroutines.delay

private const val ICON_SWAP_MILLIS = 220

/** How long the button holds its look after sending, until Aira starts on the question. */
private const val SEND_SETTLE_MILLIS = 300L

private enum class SendButton { Idle, Send, Stop }

/**
 * Where a question to Aira is typed, the same in her chat and in the reader's peek bar, and built
 * as June's message box in Mynt: a capsule of glass over whatever scrolls beneath it
 * ([LocalGlassSource]), a ✦ at the start, and one round button at the end that sends, or stops
 * Aira while she [isWorking].
 */
@Composable
fun AiraInputField(
    text: String,
    onTextChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    canSend: Boolean,
    isWorking: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    sendLabel: String,
    stopLabel: String,
    modifier: Modifier = Modifier,
    tint: Color = glassTint()
) {
    val haptic = LocalHapticFeedback.current
    val send = {
        if (canSend && !isWorking) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onSend()
        }
    }
    TextField(
        value = text,
        onValueChange = onTextChange,
        enabled = enabled,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    // Full strength: faded, it all but vanishes on the glass
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        trailingIcon = {
            RoundSendButton(
                state = when {
                    isWorking -> SendButton.Stop
                    canSend -> SendButton.Send
                    else -> SendButton.Idle
                },
                onSend = send,
                onStop = {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onStop()
                },
                sendLabel = sendLabel,
                stopLabel = stopLabel,
                modifier = Modifier.padding(end = 8.dp)
            )
        },
        modifier = modifier
            // Ahead of the size animation, so the glass follows the field as it eases
            .glass(
                source = LocalGlassSource.current,
                shape = CircleShape,
                tint = tint,
                castShadow = false
            )
            .animateContentSize(),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            // The glass brings its own colour
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Send
        ),
        keyboardActions = KeyboardActions(onSend = { send() }),
        maxLines = 5,
        minLines = 1
    )
}

/**
 * A fixed circle whose colour eases from one state to the next. Its icon rises from ↑ to ■ and
 * drops back the other way.
 */
@Composable
private fun RoundSendButton(
    state: SendButton,
    onSend: () -> Unit,
    onStop: () -> Unit,
    sendLabel: String,
    stopLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f

    // Sending clears the field a moment before Aira starts on the question. Held back briefly, the
    // button goes from send to stop without dimming in between.
    var shown by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        if (state == SendButton.Idle && shown == SendButton.Send) delay(SEND_SETTLE_MILLIS)
        shown = state
    }

    val fill by animateColorAsState(
        targetValue = when {
            shown != SendButton.Send -> colors.secondaryContainer
            isDark -> colors.onSurface
            else -> colors.primary
        },
        animationSpec = tween(200),
        label = "sendButtonFill"
    )
    val ink by animateColorAsState(
        targetValue = when (shown) {
            SendButton.Stop -> colors.onSecondaryContainer
            SendButton.Send -> if (isDark) colors.surface else colors.onPrimary
            SendButton.Idle -> colors.onSecondaryContainer.copy(alpha = 0.6f)
        },
        animationSpec = tween(200),
        label = "sendButtonInk"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = state != SendButton.Idle,
                role = Role.Button,
                onClick = { if (state == SendButton.Stop) onStop() else onSend() }
            )
    ) {
        AnimatedContent(
            targetState = shown == SendButton.Stop,
            transitionSpec = {
                val slide = tween<IntOffset>(ICON_SWAP_MILLIS, easing = FastOutSlowInEasing)
                val fade = tween<Float>(ICON_SWAP_MILLIS)
                val rises = targetState
                (slideInVertically(slide) { if (rises) it else -it } + fadeIn(fade)) togetherWith
                    (slideOutVertically(slide) { if (rises) -it else it } + fadeOut(fade)) using
                    SizeTransform(clip = false)
            },
            label = "sendButtonIcon"
        ) { stop ->
            Icon(
                imageVector = if (stop) Icons.Filled.Stop else Icons.Filled.ArrowUpward,
                contentDescription = if (stop) stopLabel else sendLabel,
                tint = ink,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
