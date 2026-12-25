package com.yugentech.quill.theme.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.theme.ThemeRepository
import com.yugentech.theme.models.ThemeConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
    private val themeRepository: ThemeRepository,
    hapticsEnabledFlow: Flow<Boolean>
) : ViewModel() {

    // The "Haptic Feedback" switch in Settings; QuillTheme gates all UI haptics on it.
    val hapticsEnabled: StateFlow<Boolean> = hapticsEnabledFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    // Updated immediately on every change, so the UI re-themes without waiting for DataStore.
    private val _themeConfiguration = MutableStateFlow(ThemeConfiguration())

    val themeConfiguration: StateFlow<ThemeConfiguration> = _themeConfiguration.asStateFlow()

    /** Changes still being saved. What's stored is behind the screen until they are. */
    private var saving = 0

    init {
        viewModelScope.launch {
            themeRepository.themeConfiguration.collect { config ->
                // With quick taps, an earlier one read back here would undo the latest for a moment.
                if (saving == 0) _themeConfiguration.value = config
            }
        }
    }

    fun updateTheme(config: ThemeConfiguration) {
        _themeConfiguration.value = config

        saving++
        viewModelScope.launch {
            try {
                themeRepository.setThemeConfig(config)
            } finally {
                saving--
            }
        }
    }
}
