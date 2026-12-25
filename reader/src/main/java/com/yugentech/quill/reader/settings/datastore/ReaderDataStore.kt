package com.yugentech.quill.reader.settings.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yugentech.quill.reader.settings.model.PaperSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReaderDataStore(
    private val dataStore: DataStore<Preferences>
) {

    companion object {
        private val EPUB_PREFS_KEY = stringPreferencesKey("epub_prefs_json")
        private val REALISTIC_PAGES_KEY = booleanPreferencesKey("realistic_pages")
        private val PAPER_KEY = booleanPreferencesKey("paper")
        private val PAPER_FOLLOWS_LIGHT_KEY = booleanPreferencesKey("paper_follows_light")
        private val PAPER_BRIGHTNESS_KEY = floatPreferencesKey("paper_brightness")
        private val PAPER_WARMTH_KEY = floatPreferencesKey("paper_warmth")
        private val VOLUME_NAV_KEY = booleanPreferencesKey("volume_navigation")
        private val NIGHT_LIGHT_KEY = booleanPreferencesKey("night_light")
        private val AUTO_PLAY_SOUND_KEY = booleanPreferencesKey("auto_play_sound")
        private val LAST_SELECTED_SOUND_KEY = stringPreferencesKey("last_selected_sound")
        private val SOUND_ENABLED_KEY = booleanPreferencesKey("sound_enabled")
    }

    val preferencesJsonFlow: Flow<String?> = dataStore.data.map { it[EPUB_PREFS_KEY] }
    val realisticPagesFlow: Flow<Boolean> = dataStore.data.map { it[REALISTIC_PAGES_KEY] ?: false }
    val paperFlow: Flow<PaperSettings> = dataStore.data.map {
        val defaults = PaperSettings()
        PaperSettings(
            enabled = it[PAPER_KEY] ?: defaults.enabled,
            followsLight = it[PAPER_FOLLOWS_LIGHT_KEY] ?: defaults.followsLight,
            brightness = it[PAPER_BRIGHTNESS_KEY] ?: defaults.brightness,
            warmth = it[PAPER_WARMTH_KEY] ?: defaults.warmth
        )
    }
    val volumeNavFlow: Flow<Boolean> = dataStore.data.map { it[VOLUME_NAV_KEY] ?: false }
    val nightLightFlow: Flow<Boolean> = dataStore.data.map { it[NIGHT_LIGHT_KEY] ?: false }
    val autoPlaySoundFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_PLAY_SOUND_KEY] ?: false }
    val lastSelectedSoundFlow: Flow<String?> = dataStore.data.map { it[LAST_SELECTED_SOUND_KEY] }
    val soundEnabledFlow: Flow<Boolean> = dataStore.data.map { it[SOUND_ENABLED_KEY] ?: true }

    suspend fun savePreferencesJson(jsonString: String) {
        dataStore.edit { prefs -> prefs[EPUB_PREFS_KEY] = jsonString }
    }

    suspend fun saveRealisticPages(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[REALISTIC_PAGES_KEY] = enabled }
    }

    suspend fun savePaper(paper: PaperSettings) {
        dataStore.edit { prefs ->
            prefs[PAPER_KEY] = paper.enabled
            prefs[PAPER_FOLLOWS_LIGHT_KEY] = paper.followsLight
            prefs[PAPER_BRIGHTNESS_KEY] = paper.brightness
            prefs[PAPER_WARMTH_KEY] = paper.warmth
        }
    }

    suspend fun saveVolumeNav(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[VOLUME_NAV_KEY] = enabled }
    }

    suspend fun saveNightLight(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[NIGHT_LIGHT_KEY] = enabled }
    }

    suspend fun saveAutoPlaySound(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[AUTO_PLAY_SOUND_KEY] = enabled }
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[SOUND_ENABLED_KEY] = enabled }
    }

    suspend fun saveLastSelectedSound(soundId: String) {
        dataStore.edit { prefs -> prefs[LAST_SELECTED_SOUND_KEY] = soundId }
    }
}