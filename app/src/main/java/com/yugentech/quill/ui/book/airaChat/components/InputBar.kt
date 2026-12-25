package com.yugentech.quill.ui.book.airaChat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.yugentech.quill.R
import com.yugentech.theme.components.AiraInputField
import com.yugentech.theme.layout.readableSidePadding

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
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = WindowInsets.isImeVisible
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isImeVisible) {
        if (!isImeVisible) focusManager.clearFocus()
    }

    // As June's: 24dp in from each side and 12dp off the bottom with the keyboard closed, easing
    // out to 8dp and down to 4dp as it opens
    val kbFraction = (imeBottom / 300.dp).coerceIn(0f, 1f)
    val horizontalPadding = lerp(24.dp, 8.dp, kbFraction)
    val topPadding = lerp(0.dp, 4.dp, kbFraction)
    val bottomPadding = lerp(12.dp, 4.dp, kbFraction)

    val surfaceColor = MaterialTheme.colorScheme.surface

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
        AiraInputField(
            text = inputText,
            onTextChange = onInputChange,
            placeholder = stringResource(if (isEnabled) R.string.aira_input_hint else R.string.aira_thinking),
            enabled = isEnabled,
            canSend = inputText.isNotBlank() && isEnabled,
            isWorking = isStreaming,
            onSend = {
                onSend()
                keyboardController?.hide()
                focusManager.clearFocus()
            },
            onStop = onStop,
            sendLabel = stringResource(R.string.send),
            stopLabel = stringResource(R.string.stop),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(horizontal = readableSidePadding(horizontalPadding))
                .padding(top = topPadding, bottom = bottomPadding)
        )
    }
}
