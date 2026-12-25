package com.yugentech.quill.reader.ui.components.settingsSheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.settings.model.PaperSettings
import com.yugentech.quill.reader.settings.model.ReaderSettings
import com.yugentech.quill.reader.ui.components.engine.ReaderDefaults
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ReaderSettingsSheet
import com.yugentech.quill.reader.ui.components.settingsSheet.components.SectionLabel
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ThemeOption
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ThemePreset
import com.yugentech.quill.reader.ui.components.settingsSheet.components.ToggleTile
import com.yugentech.theme.components.PillChoice
import com.yugentech.theme.tokens.spacing
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi

/** How the book is shown: how its pages turn, their colour, and the light on them. */
@OptIn(ExperimentalReadiumApi::class)
@Composable
fun PageSheet(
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

    ReaderSettingsSheet(
        title = stringResource(R.string.reader_page_settings),
        fillsScreen = false,
        onReset = {
            val defaults = ReaderDefaults.getPreferences()
            onPreferencesChange(
                epub.copy(
                    scroll = defaults.scroll,
                    theme = defaults.theme,
                    backgroundColor = defaults.backgroundColor,
                    textColor = defaults.textColor
                )
            )
            onRealisticPagesChange(false)
            onPaperChange(PaperSettings())
            onVolumeNavigationChange(false)
            onNightLightChange(false)
        },
        onDismiss = onDismiss
    ) { fading ->
        item {
            Column(modifier = fading) {
                SectionLabel(text = stringResource(R.string.reader_reading_mode))
                val isScroll = epub.scroll ?: false
                // On paper, pages don't slide: they change all at once
                val paged = if (preferences.paper.enabled) R.string.reader_eink else R.string.reader_paged
                val modes = listOf(paged, R.string.reader_realistic, R.string.reader_scroll)
                PillChoice(
                    count = modes.size,
                    selectedIndex = if (isScroll) 2 else if (preferences.realisticPages) 1 else 0,
                    onSelect = { index ->
                        if (index != 2) onRealisticPagesChange(index == 1)
                        onPreferencesChange(epub.copy(scroll = index == 2))
                    }
                ) { index ->
                    Text(
                        text = stringResource(modes[index]),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }

        item {
            Column(modifier = fading) {
                SectionLabel(text = stringResource(R.string.reader_theme))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themePresets.forEach { preset ->
                        val isSelected = !preferences.paper.enabled &&
                                epub.theme == preset.theme &&
                                epub.backgroundColor?.int == preset.bgColorInt &&
                                epub.textColor?.int == preset.textColorInt

                        ThemeOption(
                            modifier = Modifier.weight(1f),
                            color = preset.displayColor,
                            textColor = Color(preset.textColorInt ?: 0xFF2B2B2B.toInt()),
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
                                        backgroundColor = preset.bgColorInt?.let { ReadiumColor(it) },
                                        textColor = preset.textColorInt?.let { ReadiumColor(it) }
                                    )
                                )
                            }
                        )
                    }
                    ThemeOption(
                        modifier = Modifier.weight(1f),
                        color = Color(PaperShader.PAPER),
                        textColor = Color(PaperShader.INK),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = fading.height(IntrinsicSize.Max)
                ) {
                    ToggleTile(
                        title = stringResource(R.string.reader_paper_light),
                        icon = Icons.Default.LightMode,
                        checked = preferences.paper.followsLight,
                        onCheckedChange = { onPaperChange(preferences.paper.copy(followsLight = it)) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            onMatchPaper()
                        },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Text(
                            text = stringResource(R.string.reader_paper_match),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // System & advanced settings
        item {
            Column(
                modifier = fading,
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
            ) {
                SectionLabel(stringResource(R.string.reader_system_advanced))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(IntrinsicSize.Max)
                ) {
                    ToggleTile(
                        title = stringResource(R.string.reader_night_light),
                        icon = Icons.Default.Nightlight,
                        checked = preferences.nightLight,
                        onCheckedChange = onNightLightChange,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    ToggleTile(
                        title = stringResource(R.string.reader_volume_navigation),
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = preferences.volumeNavigation,
                        onCheckedChange = onVolumeNavigationChange,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}
