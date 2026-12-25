package com.yugentech.quill.reader.ui.components.settingsSheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.ui.common.GARAMOND_ASSET
import com.yugentech.quill.reader.ui.common.GOOGLE_SANS_ASSET
import com.yugentech.quill.reader.ui.common.GOUDY_ASSET
import com.yugentech.quill.reader.ui.common.LITERATA_ASSET
import com.yugentech.quill.reader.ui.common.rememberBookFont
import com.yugentech.quill.reader.ui.components.engine.ReaderDefaults
import com.yugentech.quill.reader.ui.components.settingsSheet.components.CustomSettingsSlider
import com.yugentech.quill.reader.ui.components.settingsSheet.components.FontCard
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ReaderSettingsSheet
import com.yugentech.quill.reader.ui.components.settingsSheet.components.SectionLabel
import com.yugentech.theme.components.PillChoice
import java.util.Locale
import kotlin.math.roundToInt
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.TextAlign as R2TextAlign
import org.readium.r2.shared.ExperimentalReadiumApi

/** How the book's text is set: its font, size and spacing. */
@OptIn(ExperimentalReadiumApi::class)
@Composable
fun TextSheet(
    epub: EpubPreferences,
    onPreferencesChange: (EpubPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    val fontOptions = remember {
        listOf(
            Triple("Literata", ReaderDefaults.FONT_LITERATA, LITERATA_ASSET),
            Triple("Goudy", ReaderDefaults.FONT_GOUDY, GOUDY_ASSET),
            Triple("Garamond", ReaderDefaults.FONT_GARAMOND, GARAMOND_ASSET),
            Triple("Google Sans", ReaderDefaults.FONT_GOOGLE_SANS, GOOGLE_SANS_ASSET),
            Triple("Serif", ReaderDefaults.FONT_SERIF, null)
        )
    }

    var activeSlider by remember { mutableStateOf<String?>(null) }
    val onDraggingChanged: (String, Boolean) -> Unit = { label, isDragged ->
        if (isDragged) activeSlider = label
        else if (activeSlider == label) activeSlider = null
    }

    ReaderSettingsSheet(
        title = stringResource(R.string.reader_text_settings),
        fillsScreen = true,
        isPreviewing = activeSlider != null,
        onReset = {
            // Everything but what the Page sheet has
            onPreferencesChange(
                ReaderDefaults.getPreferences().copy(
                    scroll = epub.scroll,
                    theme = epub.theme,
                    backgroundColor = epub.backgroundColor,
                    textColor = epub.textColor
                )
            )
        },
        onDismiss = onDismiss
    ) { fading ->
        item {
            Column(modifier = fading) {
                SectionLabel(text = stringResource(R.string.reader_font_family))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(fontOptions) { (label, font, asset) ->
                        FontCard(
                            label = label,
                            fontFamily = if (asset != null) rememberBookFont(asset) else FontFamily.Serif,
                            isSelected = epub.fontFamily == font,
                            onClick = { onPreferencesChange(epub.copy(fontFamily = font)) }
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = fading) {
                SectionLabel(stringResource(R.string.reader_alignment))
                val currentAlign = when (val align = epub.textAlign) {
                    null, R2TextAlign.START -> R2TextAlign.LEFT
                    else -> align
                }
                PillChoice(
                    count = alignments.size,
                    selectedIndex = alignments.indexOfFirst { it.align == currentAlign },
                    onSelect = { onPreferencesChange(epub.copy(textAlign = alignments[it].align)) }
                ) { index ->
                    Icon(alignments[index].icon, stringResource(alignments[index].label))
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val currentFontSize = (epub.fontSize ?: 1.15).toFloat()
                val displayFontSize =
                    10 + ((currentFontSize - 0.55f) / 0.15f).roundToInt() * 2

                CustomSettingsSlider(
                    label = "Font Size",
                    value = currentFontSize,
                    valueString = "$displayFontSize",
                    onValueChange = { onPreferencesChange(epub.copy(fontSize = it.toDouble())) },
                    valueRange = 0.55f..2.65f,
                    steps = 13,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged,
                    leadingContent = {
                        Text(
                            "A",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingContent = {
                        Text(
                            "A",
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                val currentFontWeight = (epub.fontWeight ?: 1.0).toFloat()
                CustomSettingsSlider(
                    label = "Font Weight",
                    value = currentFontWeight,
                    valueString = String.format(Locale.US, "%.1fx", currentFontWeight),
                    // Rounded to a tenth so float drift can't show as 0.9 when it's 1.0
                    onValueChange = {
                        onPreferencesChange(epub.copy(fontWeight = (it * 10).roundToInt() / 10.0))
                    },
                    // Stops every 0.1, so the 1.0 default is one of them (every 0.2
                    // from 0.5 skipped it: the slider snapped to 0.9 or 1.1)
                    valueRange = 0.5f..2.5f,
                    steps = 19,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged
                )

                val currentLineHeight = (epub.lineHeight ?: 1.5).toFloat()
                CustomSettingsSlider(
                    label = "Line Spacing",
                    value = currentLineHeight,
                    valueString = String.format(Locale.US, "%.2fx", currentLineHeight),
                    onValueChange = { onPreferencesChange(epub.copy(lineHeight = it.toDouble())) },
                    valueRange = 1.0f..2.5f,
                    steps = 5,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged
                )

                val currentMargin = (epub.pageMargins ?: 1.0).toFloat()
                CustomSettingsSlider(
                    label = "Page Margins",
                    value = currentMargin,
                    valueString = String.format(Locale.US, "%.2fx", currentMargin),
                    onValueChange = { onPreferencesChange(epub.copy(pageMargins = it.toDouble())) },
                    valueRange = 0.5f..2.5f,
                    steps = 7,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged
                )

                val currentWordSpacing = (epub.wordSpacing ?: 0.0).toFloat()
                CustomSettingsSlider(
                    label = "Word Spacing",
                    value = currentWordSpacing,
                    valueString = if (currentWordSpacing == 0f) stringResource(R.string.reader_default)
                    else String.format(Locale.US, "+%.2fx", currentWordSpacing),
                    onValueChange = { onPreferencesChange(epub.copy(wordSpacing = it.toDouble())) },
                    valueRange = 0.0f..1.0f,
                    steps = 3,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged
                )

                val currentLetterSpacing = (epub.letterSpacing ?: 0.0).toFloat()
                CustomSettingsSlider(
                    label = "Letter Spacing",
                    value = currentLetterSpacing,
                    valueString = if (currentLetterSpacing == 0f) stringResource(R.string.reader_default)
                    else String.format(Locale.US, "+%.2fx", currentLetterSpacing),
                    onValueChange = { onPreferencesChange(epub.copy(letterSpacing = it.toDouble())) },
                    valueRange = 0.0f..0.5f,
                    steps = 4,
                    activeSlider = activeSlider,
                    onDraggingChanged = onDraggingChanged
                )
            }
        }
    }
}

@OptIn(ExperimentalReadiumApi::class)
private class AlignmentOption(val align: R2TextAlign, val icon: ImageVector, val label: Int)

@OptIn(ExperimentalReadiumApi::class)
private val alignments = listOf(
    AlignmentOption(R2TextAlign.LEFT, Icons.AutoMirrored.Filled.FormatAlignLeft, R.string.reader_align_left),
    AlignmentOption(R2TextAlign.CENTER, Icons.Default.FormatAlignCenter, R.string.reader_align_center),
    AlignmentOption(R2TextAlign.JUSTIFY, Icons.Default.FormatAlignJustify, R.string.reader_align_justified),
    AlignmentOption(R2TextAlign.RIGHT, Icons.AutoMirrored.Filled.FormatAlignRight, R.string.reader_align_right)
)
