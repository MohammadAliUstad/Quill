package com.yugentech.quill.reader.ui.components.aira.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.viewmodel.quick.QuickUiState
import com.yugentech.theme.components.AiraInputField

private val loadingPlaceholders = listOf(
    R.string.reader_thinking_1,
    R.string.reader_thinking_2,
    R.string.reader_thinking_3,
    R.string.reader_thinking_4,
    R.string.reader_thinking_5,
    R.string.reader_thinking_6,
    R.string.reader_thinking_7,
    R.string.reader_thinking_8,
    R.string.reader_thinking_9,
    R.string.reader_thinking_10,
    R.string.reader_thinking_11,
    R.string.reader_thinking_12
)

@Composable
fun InputBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    airaUiState: QuickUiState,
    horizontalPadding: Dp,
    onSend: (String) -> Unit,
    onStop: () -> Unit
) {
    val placeholderTexts = loadingPlaceholders.map { stringResource(it) }
    var loadingPlaceholder by remember { mutableStateOf("") }
    var lastPlaceholderIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(airaUiState.isLoading) {
        if (airaUiState.isLoading) {
            var index: Int
            do { index = loadingPlaceholders.indices.random() }
            while (index == lastPlaceholderIndex && loadingPlaceholders.size > 1)
            lastPlaceholderIndex = index
            loadingPlaceholder = placeholderTexts[index]
        } else {
            loadingPlaceholder = ""
        }
    }

    AiraInputField(
        text = inputText,
        onTextChange = onInputChange,
        placeholder = if (airaUiState.isLoading) loadingPlaceholder else stringResource(R.string.reader_ask_anything),
        enabled = !airaUiState.isLoading,
        canSend = inputText.isNotBlank() && !airaUiState.isLoading,
        isWorking = airaUiState.isStreaming || airaUiState.isLoading,
        onSend = { onSend(inputText) },
        onStop = onStop,
        sendLabel = stringResource(R.string.reader_send),
        stopLabel = stringResource(R.string.reader_stop),
        // A step off the sheet's own colour, so the glass shows on it with nothing beneath
        tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    )
}
