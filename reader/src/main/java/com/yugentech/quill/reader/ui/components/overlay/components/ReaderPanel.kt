package com.yugentech.quill.reader.ui.components.overlay.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.ui.components.aira.components.AiraPeekAvatar
import com.yugentech.quill.reader.ui.components.overlay.ReaderOverlayState
import com.yugentech.theme.glass.glassTint
import com.yugentech.theme.layout.ReadableContentWidth
import com.yugentech.theme.layout.isCompactHeight
import com.yugentech.theme.layout.systemSidePadding
import kotlin.math.roundToInt

private val PanelShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

/**
 * The reader's bottom controls, one panel across the foot of the screen, out to its edges: where the reader is, the
 * slider through the book, and the ways to its contents, sounds, pages, text and Aira.
 */
@Composable
fun ReaderPanel(
    readerOverlayState: ReaderOverlayState,
    sliderPosition: Float,
    interactionSource: MutableInteractionSource,
    currentPage: Int,
    showAira: Boolean,
    onSeek: (Float) -> Unit,
    onTocClick: () -> Unit,
    onSoundClick: () -> Unit,
    onPageClick: () -> Unit,
    onTextClick: () -> Unit,
    onAiraClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompact = isCompactHeight()
    val buttons: @Composable (Modifier, Dp) -> Unit = { rowModifier, size ->
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelButton(Icons.AutoMirrored.Rounded.FormatListBulleted, stringResource(R.string.reader_toc_title), size, onTocClick)
            PanelButton(Icons.Rounded.GraphicEq, stringResource(R.string.reader_ambient_sounds), size, onSoundClick)
            PanelButton(Icons.Rounded.AutoStories, stringResource(R.string.reader_page_settings), size, onPageClick)
            PanelButton(Icons.Rounded.FormatSize, stringResource(R.string.reader_text_settings), size, onTextClick)
            AnimatedVisibility(
                visible = showAira,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                val haptic = LocalHapticFeedback.current
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        onAiraClick()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    AiraPeekAvatar(size = size, description = stringResource(R.string.reader_ask_aira))
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // What sets it apart from a page of nearly the same colour
            .dropShadow(PanelShape, Shadow(radius = 26.dp, color = Color.Black.copy(alpha = 0.14f)))
            .background(glassTint().copy(alpha = 1f), PanelShape)
            // Only what's in it keeps clear of the system bars, and to a readable width
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(horizontal = systemSidePadding())
            .wrapContentWidth()
            .widthIn(max = ReadableContentWidth)
            .padding(horizontal = 20.dp)
            .padding(top = if (isCompact) 12.dp else 22.dp, bottom = if (isCompact) 4.dp else 12.dp)
    ) {
        if (isCompact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Place(readerOverlayState, sliderPosition, currentPage, Modifier.weight(1f))
                buttons(Modifier.padding(start = 20.dp).widthIn(max = 286.dp).fillMaxWidth(), 48.dp)
            }
        } else {
            Place(readerOverlayState, sliderPosition, currentPage, Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
        }

        PlaceSlider(readerOverlayState.totalPages, sliderPosition, interactionSource, onSeek)

        if (!isCompact) {
            Spacer(Modifier.height(10.dp))
            buttons(Modifier.fillMaxWidth(), 58.dp)
        }
    }
}

/** The chapter being read and how far it goes; the page and how far through the book it is. */
@Composable
private fun Place(
    state: ReaderOverlayState,
    sliderPosition: Float,
    currentPage: Int,
    modifier: Modifier
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (state.chapterPagesLeft == 0) stringResource(R.string.reader_chapter_end)
                else pluralStringResource(R.plurals.reader_pages_left, state.chapterPagesLeft, state.chapterPagesLeft),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                maxLines = 1
            )
            Text(
                text = state.chapterTitle.ifBlank { stringResource(R.string.reader_chapter) },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(start = 16.dp, bottom = 3.dp)
        ) {
            Text(
                text = "${(sliderPosition * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.reader_page_of, currentPage, state.totalPages),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlaceSlider(
    totalPages: Int,
    sliderPosition: Float,
    interactionSource: MutableInteractionSource,
    onSeek: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var draggingValue by remember { mutableFloatStateOf(-1f) }
    // The last page that ticked, so a page doesn't tick twice
    var lastHapticPage by remember { mutableIntStateOf(-1) }

    BookSlider(
        value = if (draggingValue >= 0f) draggingValue else sliderPosition,
        interactionSource = interactionSource,
        onValueChange = { position ->
            draggingValue = position
            val page = (position * (totalPages - 1)).roundToInt() + 1
            if (page != lastHapticPage) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                lastHapticPage = page
            }
            onSeek(position)
        },
        onValueChangeFinished = { draggingValue = -1f },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PanelButton(icon: ImageVector, description: String, size: Dp, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(size)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.padding((size - 24.dp) / 2))
    }
}
