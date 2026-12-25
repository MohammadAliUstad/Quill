package com.yugentech.quill.theme.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber

class ThemeService(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val IS_AMOLED_MODE_KEY = booleanPreferencesKey("is_amoled_mode")
    }

    val themeConfiguration: Flow<ThemeConfiguration> = dataStore.data
        .catch {
            Timber.e(it, "Error reading theme preferences")
            emit(emptyPreferences())
        }
        .map { prefs ->
            val savedMode = prefs[THEME_MODE_KEY]
            ThemeConfiguration(
                themeMode = ThemeMode.entries.firstOrNull { it.name == savedMode } ?: ThemeMode.SYSTEM,
                isAmoledMode = prefs[IS_AMOLED_MODE_KEY] ?: false
            )
        }

    suspend fun updateThemeConfig(config: ThemeConfiguration) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = config.themeMode.name
            prefs[IS_AMOLED_MODE_KEY] = config.isAmoledMode
        }
    }
}
