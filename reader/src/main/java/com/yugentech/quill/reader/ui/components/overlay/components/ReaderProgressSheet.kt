package com.yugentech.quill.reader.ui.components.overlay.components

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.yugentech.theme.layout.isCompactHeight
import com.yugentech.theme.layout.readableSidePadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.ui.components.overlay.ReaderOverlayState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderProgressSheet(
    readerOverlayState: ReaderOverlayState,
    sliderPosition: Float,
    interactionSource: MutableInteractionSource,
    currentPage: Int,
    onSeek: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isCompact = isCompactHeight()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(horizontal = readableSidePadding(24.dp))
                .padding(top = if (isCompact) 12.dp else 20.dp, bottom = if (isCompact) 8.dp else 24.dp)
        ) {
            ChapterProgressHeader(
                chapterTitle = readerOverlayState.chapterTitle,
                chapterPagesLeft = readerOverlayState.chapterPagesLeft
            )

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 12.dp))

            // Track the last page that triggered a haptic to prevent double-firing
            var lastHapticPage by remember { mutableIntStateOf(currentPage) }
            var draggingValue by remember { mutableFloatStateOf(-1f) }
            val displayValue = if (draggingValue >= 0f) draggingValue else sliderPosition

            Slider(
                value = displayValue,
                onValueChange = { newPos ->
                    draggingValue = newPos
                    val newPage = (newPos * (readerOverlayState.totalPages - 1)).roundToInt() + 1
                    if (newPage != lastHapticPage) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        lastHapticPage = newPage
                    }
                    onSeek(newPos)
                },
                onValueChangeFinished = { draggingValue = -1f },
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )
            )

            BookProgressFooter(
                currentPage = currentPage,
                totalPages = readerOverlayState.totalPages,
                sliderPosition = displayValue
            )
        }
    }
}
