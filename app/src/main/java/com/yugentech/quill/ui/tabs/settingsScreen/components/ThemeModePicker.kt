package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.quill.R
import com.yugentech.quill.theme.viewmodel.ThemeViewModel
import com.yugentech.theme.LocalThemeReveal
import com.yugentech.theme.SLOW_FADE_MS
import com.yugentech.theme.components.PillChoice
import com.yugentech.theme.models.ThemeMode

/** Light, dark or the phone's own, fading the whole screen over as the Theme & Colors screen does. */
@Composable
fun ThemeModePicker(themeViewModel: ThemeViewModel, modifier: Modifier = Modifier) {
    val config by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()
    val reveal = LocalThemeReveal.current
    val modes = ThemeMode.entries

    PillChoice(
        count = modes.size,
        selectedIndex = modes.indexOf(config.themeMode),
        onSelect = { index ->
            if (modes[index] != config.themeMode) {
                val apply = { themeViewModel.updateTheme(config.copy(themeMode = modes[index])) }
                reveal?.fade(apply, SLOW_FADE_MS) ?: apply()
            }
        },
        modifier = modifier
    ) { index ->
        Text(
            text = stringResource(
                when (modes[index]) {
                    ThemeMode.LIGHT -> R.string.light
                    ThemeMode.DARK -> R.string.dark
                    ThemeMode.SYSTEM -> R.string.system
                }
            ),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}
