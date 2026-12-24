package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyPrefsStore: DataStore<Preferences> by preferencesDataStore(name = "bcs_pathshala_prefs")

data class ReaderPreferences(
    val fontScale: Float = 1.0f,
    val preferSerifBengali: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val SERIF_BENGALI = booleanPreferencesKey("prefer_serif_bengali")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferences: Flow<ReaderPreferences> = context.applicationContext.studyPrefsStore.data
        .map { prefs ->
            val rawTheme = prefs[Keys.THEME_MODE]
            ReaderPreferences(
                fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.8f, 1.8f),
                preferSerifBengali = prefs[Keys.SERIF_BENGALI] ?: false,
                themeMode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM,
            )
        }

    suspend fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.8f)
        context.applicationContext.studyPrefsStore.edit { it[Keys.FONT_SCALE] = clamped }
    }

    suspend fun setPreferSerifBengali(enabled: Boolean) {
        context.applicationContext.studyPrefsStore.edit { it[Keys.SERIF_BENGALI] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.studyPrefsStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
