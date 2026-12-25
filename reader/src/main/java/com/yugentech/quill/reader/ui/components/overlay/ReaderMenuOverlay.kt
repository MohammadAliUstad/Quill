package com.yugentech.quill.reader.ui.components.overlay

import com.yugentech.quill.reader.ui.components.overlay.components.ReaderPanel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.yugentech.theme.glass.LocalGlassSource
import com.yugentech.theme.glass.GlassSource
import com.yugentech.theme.layout.systemSidePadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.yugentech.quill.reader.viewmodel.quick.QuickUiState
import com.yugentech.quill.reader.sound.model.BackgroundSound
import com.yugentech.quill.reader.ui.components.aira.AiraPeekBar
import com.yugentech.quill.reader.ui.components.overlay.components.ReaderTopBar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderMenuOverlay(
    modifier: Modifier = Modifier,
    // The page under the controls, and its colour
    glass: GlassSource,
    pageColor: Color,
    isVisible: Boolean,
    isPro: Boolean,
    showBottomControls: Boolean = true,
    showAiraPeek: Boolean = false,
    readerOverlayState: ReaderOverlayState,
    airaUiState: QuickUiState = QuickUiState(),
    currentSound: BackgroundSound = BackgroundSound.NONE,
    lastSelectedSound: BackgroundSound = BackgroundSound.RAIN,
    soundEnabled: Boolean = true,
    onAction: (ReaderAction) -> Unit
) {
    var sliderPosition by remember { mutableFloatStateOf(readerOverlayState.progress) }
    val interactionSource = remember { MutableInteractionSource() }
    val isDragging by interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isDragging) {
        if (isDragging) onAction(ReaderAction.OnScrubStart) else onAction(ReaderAction.OnScrubEnd)
    }

    LaunchedEffect(readerOverlayState.progress) {
        if (!isDragging) sliderPosition = readerOverlayState.progress
    }

    val currentPage = remember(sliderPosition, readerOverlayState.totalPages) {
        val lastPage = (readerOverlayState.totalPages - 1).coerceAtLeast(0)
        (sliderPosition * lastPage).roundToInt().coerceIn(0, lastPage) + 1
    }

    CompositionLocalProvider(LocalGlassSource provides glass) { Box(modifier = modifier.fillMaxSize()) {
        // Quietens the page while its controls are up. Touches go through to the page.
        AnimatedVisibility(
            visible = isVisible && !showAiraPeek,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(250))
        ) {
            Box(Modifier.fillMaxSize().background(pageColor.copy(alpha = 0.5f)))
        }

        Box(modifier = Modifier.align(Alignment.TopCenter)) {
            ReaderTopBar(
                isVisible = isVisible && !showAiraPeek,
                bookTitle = readerOverlayState.bookTitle,
                currentSound = currentSound,
                lastSelectedSound = lastSelectedSound,
                soundEnabled = soundEnabled,
                onBackClick = { onAction(ReaderAction.OnBackClick) },
                onSoundToggle = { onAction(ReaderAction.OnSoundQuickToggle) }
            )
        }

        AiraPeekBar(
            isVisible = showAiraPeek,
            selectedText = readerOverlayState.selectedText,
            selectedTextLocator = readerOverlayState.selectedTextLocator,
            currentChapterIndex = readerOverlayState.currentChapterIndex,
            airaUiState = airaUiState,
            onQuickAction = { onAction(ReaderAction.OnQuickAction(it)) },
            onSendMessage = { onAction(ReaderAction.OnAiraSend(it)) },
            onDismiss = { onAction(ReaderAction.OnAiraDismiss) },
            onStop = { onAction(ReaderAction.OnStopGeneration) },
            onClearSelection = { onAction(ReaderAction.OnClearSelection) }
        )

        AnimatedVisibility(
            visible = isVisible && showBottomControls,
            enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeIn(),
            exit = slideOutVertically(tween(250, easing = FastOutSlowInEasing)) { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = systemSidePadding())
        ) {
            ReaderPanel(
                readerOverlayState = readerOverlayState,
                sliderPosition = sliderPosition,
                interactionSource = interactionSource,
                currentPage = currentPage,
                showAira = airaUiState.isReady,
                onSeek = { onAction(ReaderAction.OnSeek(it)) },
                onTocClick = { onAction(ReaderAction.OnTocClick) },
                onSoundClick = { onAction(ReaderAction.OnSoundClick) },
                onSettingsClick = { onAction(ReaderAction.OnSettingsClick) },
                onAiraClick = { onAction(ReaderAction.OnAskAiraClick) }
            )
        }
    } }
}
