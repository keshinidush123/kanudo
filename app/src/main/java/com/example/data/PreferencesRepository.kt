package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "chrono_prefs")

enum class ClockStyle { ANALOG, DIGITAL }
enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class AppLanguage { ENGLISH, GUJARATI }

data class ChronoSettings(
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.ANALOG,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val bedsideBrightness: Float = 0.72f,
    val clockFaceConfig: ClockFaceConfig = ClockFaceConfig()
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_24_HOUR = booleanPreferencesKey("is_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val BEDSIDE_BRIGHTNESS = floatPreferencesKey("bedside_brightness")
        val CLOCK_FACE_JSON = stringPreferencesKey("clock_face_json")
    }

    val settingsFlow: Flow<ChronoSettings> = context.dataStore.data.map { prefs ->
        val styleName = prefs[Keys.CLOCK_STYLE] ?: ClockStyle.ANALOG.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val langName = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.name
        ChronoSettings(
            is24Hour = prefs[Keys.IS_24_HOUR] ?: false,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            clockStyle = runCatching { ClockStyle.valueOf(styleName) }.getOrDefault(ClockStyle.ANALOG),
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            language = runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.ENGLISH),
            bedsideBrightness = prefs[Keys.BEDSIDE_BRIGHTNESS] ?: 0.72f,
            clockFaceConfig = ClockFaceConfig.fromJsonString(prefs[Keys.CLOCK_FACE_JSON])
        )
    }

    suspend fun set24Hour(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_24_HOUR] = enabled }
        ClockFaceConfigStore.save(context, ClockFaceConfigStore.load(context), is24Hour = enabled)
    }

    suspend fun setShowSeconds(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SECONDS] = enabled }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.dataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setBedsideBrightness(brightness: Float) {
        context.dataStore.edit { it[Keys.BEDSIDE_BRIGHTNESS] = brightness.coerceIn(0.15f, 1.0f) }
    }

    suspend fun setClockFaceConfig(config: ClockFaceConfig, is24Hour: Boolean) {
        context.dataStore.edit { it[Keys.CLOCK_FACE_JSON] = config.toJsonString() }
        ClockFaceConfigStore.save(context, config, is24Hour = is24Hour)
    }
}
