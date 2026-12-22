package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "agent71_settings")

class SettingsRepository(private val context: Context) {
    private val sfxKey = floatPreferencesKey("sfx_volume")
    private val musicKey = floatPreferencesKey("music_volume")
    private val graphicsKey = stringPreferencesKey("graphics_quality")
    private val sensitivityKey = floatPreferencesKey("joystick_sensitivity")
    private val languageKey = stringPreferencesKey("language_code")
    private val fpsKey = booleanPreferencesKey("show_fps")

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        val gfxName = prefs[graphicsKey] ?: GraphicsQuality.HIGH.name
        val gfx = enumValues<GraphicsQuality>().firstOrNull { it.name == gfxName } ?: GraphicsQuality.HIGH
        GameSettings(
            sfxVolume = (prefs[sfxKey] ?: 0.85f).coerceIn(0f, 1f),
            musicVolume = (prefs[musicKey] ?: 0.45f).coerceIn(0f, 1f),
            graphicsQuality = gfx,
            joystickSensitivity = (prefs[sensitivityKey] ?: 1.0f).coerceIn(0.6f, 1.5f),
            languageCode = prefs[languageKey] ?: "en",
            showFps = prefs[fpsKey] ?: true
        )
    }

    suspend fun setSfxVolume(value: Float) {
        context.settingsDataStore.edit { it[sfxKey] = value.coerceIn(0f, 1f) }
    }

    suspend fun setMusicVolume(value: Float) {
        context.settingsDataStore.edit { it[musicKey] = value.coerceIn(0f, 1f) }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.settingsDataStore.edit { it[graphicsKey] = quality.name }
    }

    suspend fun setJoystickSensitivity(value: Float) {
        context.settingsDataStore.edit { it[sensitivityKey] = value.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setLanguage(code: String) {
        context.settingsDataStore.edit { it[languageKey] = if (code == "bn") "bn" else "en" }
    }

    suspend fun setShowFps(show: Boolean) {
        context.settingsDataStore.edit { it[fpsKey] = show }
    }
}
