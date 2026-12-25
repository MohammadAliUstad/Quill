package com.yugentech.quill.reader.ui.components.overlay.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.sound.model.BackgroundSound
import com.yugentech.theme.glass.GlassIconButton
import com.yugentech.theme.glass.LocalGlassSource
import com.yugentech.theme.glass.glass
import com.yugentech.theme.glass.glassTint
import com.yugentech.theme.layout.topBarInsets

private val BarHeight = 52.dp

/** The reader's top controls, floating over the page: back, the book's title, and the sound. */
@Composable
fun ReaderTopBar(
    isVisible: Boolean,
    bookTitle: String,
    currentSound: BackgroundSound,
    lastSelectedSound: BackgroundSound,
    soundEnabled: Boolean,
    onBackClick: () -> Unit,
    onSoundToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -it },
        exit = slideOutVertically(tween(250, easing = FastOutSlowInEasing)) { -it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(topBarInsets())
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            GlassIconButton(
                size = BarHeight,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onBackClick()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .height(BarHeight)
                    .glass(
                        source = LocalGlassSource.current,
                        shape = CircleShape,
                        tint = glassTint().copy(alpha = 0.72f),
                        castShadow = false
                    )
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = bookTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (soundEnabled) {
                val isPlaying = currentSound != BackgroundSound.NONE
                val soundName = stringResource((if (isPlaying) currentSound else lastSelectedSound).displayName)
                GlassIconButton(
                    size = BarHeight,
                    tint = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f) else glassTint(),
                    onClick = {
                        haptic.performHapticFeedback(
                            if (isPlaying) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                        )
                        onSoundToggle()
                    },
                    modifier = Modifier.semantics { if (isPlaying) stateDescription = soundName }
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.reader_toggle_sound)
                    )
                }
            } else {
                // As wide as the back button, so the title stays in the middle
                Box(Modifier.width(BarHeight + 8.dp))
            }
        }
    }
}
