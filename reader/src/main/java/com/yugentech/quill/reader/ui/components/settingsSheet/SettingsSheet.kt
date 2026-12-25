package com.yugentech.quill.reader.ui.components.settingsSheet

import androidx.compose.animation.animateColorAsState
import com.yugentech.theme.SheetTheme
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.reader.settings.model.PaperSettings
import com.yugentech.quill.reader.settings.model.ReaderSettings
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import com.yugentech.quill.reader.ui.components.engine.ReaderDefaults
import com.yugentech.quill.reader.ui.components.settingsSheet.components.CustomSettingsSlider
import com.yugentech.quill.reader.ui.components.settingsSheet.components.FontChip
import com.yugentech.quill.reader.ui.components.settingsSheet.components.SectionLabel
import com.yugentech.quill.reader.ui.common.components.SettingsSwitchItem
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ThemeOption
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ThemePreset
import com.yugentech.theme.tokens.spacing
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi
import java.util.Locale
import kotlin.math.roundToInt
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.navigator.preferences.TextAlign as R2TextAlign
import com.yugentech.quill.reader.R
import androidx.compose.ui.res.stringResource

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalReadiumApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun SettingsSheet(
    preferences: ReaderSettings,
    onPreferencesChange: (EpubPreferences) -> Unit,
    onRealisticPagesChange: (Boolean) -> Unit,
    onPaperChange: (PaperSettings) -> Unit,
    onMatchPaper: () -> Unit,
    onVolumeNavigationChange: (Boolean) -> Unit,
    onNightLightChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val epub = preferences.epub
    val fontOptions = remember {
        listOf(
            "Literata" to ReaderDefaults.FONT_LITERATA,
            "Goudy" to ReaderDefaults.FONT_GOUDY,
            "Garamond" to ReaderDefaults.FONT_GARAMOND,
            "Google Sans" to ReaderDefaults.FONT_GOOGLE_SANS,
            "Serif" to ReaderDefaults.FONT_SERIF
        )
    }

    val themePresets = remember {
        listOf(
            ThemePreset(
                name = R.string.reader_theme_light,
                theme = Theme.LIGHT,
                bgColorInt = 0xFFFAF9F6.toInt(),
                textColorInt = 0xFF2B2B2B.toInt(),
                displayColor = Color(0xFFFAF9F6)
            ),
            ThemePreset(
                name = R.string.reader_theme_dark,
                theme = Theme.DARK,
                bgColorInt = 0xFF1A1A1A.toInt(),
                textColorInt = 0xFFCECECE.toInt(),
                displayColor = Color(0xFF1A1A1A),
                isDarkBorder = true
            ),
            ThemePreset(
                name = R.string.reader_theme_night,
                theme = Theme.DARK,
                bgColorInt = 0xFF000000.toInt(),
                textColorInt = 0xFFA0A0A0.toInt(),
                displayColor = Color(0xFF000000),
                isDarkBorder = true
            ),
            ThemePreset(
                name = R.string.reader_theme_sepia,
                theme = Theme.SEPIA,
                bgColorInt = 0xFFF8E6C8.toInt(),
                textColorInt = 0xFF5A4634.toInt(),
                displayColor = Color(0xFFF8E6C8)
            )
        )
    }

    var activeSlider by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    val isAnyDragging = activeSlider != null

    // The sheet's own colour is read inside SheetTheme (black with AMOLED), so only how much of
    // it shows is animated here
    val sheetBgAlpha by animateFloatAsState(
        targetValue = if (isAnyDragging) 0f else 1f,
        label = "sheetBgAlpha"
    )
    val scrimColor by animateColorAsState(
        targetValue = if (isAnyDragging) Color.Transparent else BottomSheetDefaults.ScrimColor,
        label = "scrimColor"
    )
    val nonSliderAlpha by animateFloatAsState(
        targetValue = if (isAnyDragging) 0f else 1f,
        label = "nonSliderAlpha"
    )

    val onDraggingChanged: (String, Boolean) -> Unit = { label, isDragged ->
        if (isDragged) activeSlider = label
        else if (activeSlider == label) activeSlider = null
    }

    val sheetState = rememberModalBottomSheetState()

    val cornerRadius by animateDpAsState(
        targetValue = if (sheetState.targetValue == SheetValue.Expanded) 0.dp else 28.dp,
        label = "sheetCornerRadius"
    )

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        SheetTheme {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = sheetState,
                shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius),
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow.let { it.copy(alpha = it.alpha * sheetBgAlpha) },
                scrimColor = scrimColor,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 6.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    item {
                        Column(modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha }) {
                            Text(
                                text = stringResource(R.string.reader_display_settings),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.reader_display_settings_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // READING MODE (Paged, Realistic or Scroll)
                    item {
                        Column(modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha }) {
                            SectionLabel(text = stringResource(R.string.reader_reading_mode))
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val isScroll = epub.scroll ?: false
                                val isRealistic = !isScroll && preferences.realisticPages
                                // Without the check mark: with three modes, the longer names need the room
                                SegmentedButton(
                                    selected = !isScroll && !isRealistic,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onRealisticPagesChange(false)
                                        onPreferencesChange(epub.copy(scroll = false))
                                    },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                                ) {
                                    // On paper, pages don't slide: they change all at once
                                    val paged = if (preferences.paper.enabled) R.string.reader_eink else R.string.reader_paged
                                    Text(stringResource(paged), maxLines = 1)
                                }
                                SegmentedButton(
                                    selected = isRealistic,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onRealisticPagesChange(true)
                                        onPreferencesChange(epub.copy(scroll = false))
                                    },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                                ) { Text(stringResource(R.string.reader_realistic), maxLines = 1) }
                                SegmentedButton(
                                    selected = isScroll,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onPreferencesChange(epub.copy(scroll = true))
                                    },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                                ) { Text(stringResource(R.string.reader_scroll), maxLines = 1) }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha }) {
                            SectionLabel(text = stringResource(R.string.reader_theme))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                themePresets.forEach { preset ->
                                    val isSelected = !preferences.paper.enabled &&
                                            epub.theme == preset.theme &&
                                            epub.backgroundColor?.int == preset.bgColorInt &&
                                            epub.textColor?.int == preset.textColorInt

                                    ThemeOption(
                                        modifier = Modifier.weight(1f),
                                        color = preset.displayColor,
                                        label = stringResource(preset.name),
                                        isSelected = isSelected,
                                        useLightBorder = preset.isDarkBorder,
                                        onClick = {
                                            if (preferences.paper.enabled) {
                                                onPaperChange(preferences.paper.copy(enabled = false))
                                            }
                                            onPreferencesChange(
                                                epub.copy(
                                                    theme = preset.theme,
                                                    backgroundColor = preset.bgColorInt?.let {
                                                        ReadiumColor(
                                                            it
                                                        )
                                                    },
                                                    textColor = preset.textColorInt?.let { ReadiumColor(it) }
                                                )
                                            )
                                        }
                                    )
                                }
                                ThemeOption(
                                    modifier = Modifier.weight(1f),
                                    color = Color(PaperShader.PAPER),
                                    label = stringResource(R.string.reader_theme_paper),
                                    isSelected = preferences.paper.enabled,
                                    useLightBorder = false,
                                    onClick = {
                                        if (!preferences.paper.enabled) {
                                            onPaperChange(preferences.paper.copy(enabled = true))
                                            onRealisticPagesChange(true)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (preferences.paper.enabled) {
                        item {
                            Column(
                                modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha },
                                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
                            ) {
                                SettingsSwitchItem(
                                    title = stringResource(R.string.reader_paper_light),
                                    subtitle = stringResource(R.string.reader_paper_light_subtitle),
                                    checked = preferences.paper.followsLight,
                                    onCheckedChange = {
                                        onPaperChange(preferences.paper.copy(followsLight = it))
                                    }
                                )
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onMatchPaper()
                                    }
                                ) { Text(stringResource(R.string.reader_paper_match), maxLines = 1) }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha }) {
                            SectionLabel(text = stringResource(R.string.reader_font_family))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(fontOptions) { (label, font) ->
                                    FontChip(
                                        label = label,
                                        currentPrefs = epub,
                                        targetFont = font,
                                        onChange = onPreferencesChange
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha }) {
                            SectionLabel(stringResource(R.string.reader_alignment))
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val currentAlign = epub.textAlign ?: R2TextAlign.START

                                SegmentedButton(
                                    selected = currentAlign == R2TextAlign.LEFT || currentAlign == R2TextAlign.START,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onPreferencesChange(epub.copy(textAlign = R2TextAlign.LEFT))
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4)
                                ) { Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, stringResource(R.string.reader_align_left)) }

                                SegmentedButton(
                                    selected = currentAlign == R2TextAlign.CENTER,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onPreferencesChange(epub.copy(textAlign = R2TextAlign.CENTER))
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4)
                                ) { Icon(Icons.Default.FormatAlignCenter, stringResource(R.string.reader_align_center)) }

                                SegmentedButton(
                                    selected = currentAlign == R2TextAlign.JUSTIFY,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onPreferencesChange(epub.copy(textAlign = R2TextAlign.JUSTIFY))
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4)
                                ) { Icon(Icons.Default.FormatAlignJustify, stringResource(R.string.reader_align_justified)) }

                                SegmentedButton(
                                    selected = currentAlign == R2TextAlign.RIGHT,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        onPreferencesChange(epub.copy(textAlign = R2TextAlign.RIGHT))
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4)
                                ) { Icon(Icons.AutoMirrored.Filled.FormatAlignRight, stringResource(R.string.reader_align_right)) }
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

                    // System & advanced settings
                    item {
                        Column(
                            modifier = Modifier.graphicsLayer { alpha = nonSliderAlpha },
                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
                        ) {
                            SectionLabel(stringResource(R.string.reader_system_advanced))

                            SettingsSwitchItem(
                                title = stringResource(R.string.reader_night_light),
                                subtitle = stringResource(R.string.reader_night_light_subtitle),
                                checked = preferences.nightLight,
                                checkedIcon = Icons.Default.Nightlight,
                                onCheckedChange = onNightLightChange
                            )

                            SettingsSwitchItem(
                                title = stringResource(R.string.reader_volume_navigation),
                                subtitle = stringResource(R.string.reader_volume_navigation_subtitle),
                                checked = preferences.volumeNavigation,
                                checkedIcon = Icons.AutoMirrored.Filled.VolumeUp,
                                onCheckedChange = onVolumeNavigationChange
                            )
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = nonSliderAlpha },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    showResetDialog = true
                                }) {
                                Text(
                                    text = stringResource(R.string.reader_reset_defaults),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.reader_reset_defaults)) },
            text = { Text(stringResource(R.string.reader_reset_defaults_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onPreferencesChange(ReaderDefaults.getPreferences())
                        onRealisticPagesChange(false)
                        onPaperChange(PaperSettings())
                        onVolumeNavigationChange(false)
                        onNightLightChange(false)
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.reader_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(stringResource(R.string.reader_cancel)) }
            }
        )
    }
}
