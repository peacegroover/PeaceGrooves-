package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmbientSoundscape
import com.example.model.BubbleSpeed
import com.example.model.PeaceSettings
import com.example.model.PeaceStreakState
import com.example.model.PeaceThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.peaceDataStore: DataStore<Preferences> by preferencesDataStore(name = "peace_bubbles_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BUBBLE_TONES_ENABLED = booleanPreferencesKey("bubble_tones_enabled")
        val BUBBLE_TONE_VOLUME = floatPreferencesKey("bubble_tone_volume")
        val AMBIENT_SOUND_ENABLED = booleanPreferencesKey("ambient_sound_enabled")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val AMBIENT_SOUNDSCAPE = stringPreferencesKey("ambient_soundscape")
        val BUBBLE_SPEED = stringPreferencesKey("bubble_speed")
        val SHOW_WORDS_CLEARLY = booleanPreferencesKey("show_words_clearly")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_ACTIVE_EPOCH_DAY = longPreferencesKey("last_active_epoch_day")
        val POPS_TODAY = intPreferencesKey("pops_today")
    }

    val settingsFlow: Flow<PeaceSettings> = context.peaceDataStore.data.map { prefs ->
        val speedName = prefs[Keys.BUBBLE_SPEED] ?: BubbleSpeed.CALM.name
        val speed = runCatching { BubbleSpeed.valueOf(speedName) }.getOrDefault(BubbleSpeed.CALM)
        val themeName = prefs[Keys.THEME_STYLE] ?: PeaceThemeStyle.MORNING_DEW.name
        val theme = runCatching { PeaceThemeStyle.valueOf(themeName) }.getOrDefault(PeaceThemeStyle.MORNING_DEW)
        val soundscapeName = prefs[Keys.AMBIENT_SOUNDSCAPE] ?: AmbientSoundscape.SPA_HARMONY.name
        val soundscape = runCatching { AmbientSoundscape.valueOf(soundscapeName) }
            .getOrDefault(AmbientSoundscape.SPA_HARMONY)
        PeaceSettings(
            bubbleTonesEnabled = prefs[Keys.BUBBLE_TONES_ENABLED] ?: false,
            bubbleToneVolume = (prefs[Keys.BUBBLE_TONE_VOLUME] ?: 0.70f).coerceIn(0f, 1f),
            ambientSoundEnabled = prefs[Keys.AMBIENT_SOUND_ENABLED] ?: false,
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.50f).coerceIn(0f, 1f),
            ambientSoundscape = soundscape,
            bubbleSpeed = speed,
            showWordsClearly = prefs[Keys.SHOW_WORDS_CLEARLY] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            themeStyle = theme,
        )
    }

    suspend fun setBubbleTonesEnabled(enabled: Boolean) {
        context.peaceDataStore.edit { it[Keys.BUBBLE_TONES_ENABLED] = enabled }
    }

    suspend fun setBubbleToneVolume(volume: Float) {
        context.peaceDataStore.edit { it[Keys.BUBBLE_TONE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAmbientSoundEnabled(enabled: Boolean) {
        context.peaceDataStore.edit { it[Keys.AMBIENT_SOUND_ENABLED] = enabled }
    }

    suspend fun setAmbientVolume(volume: Float) {
        context.peaceDataStore.edit { it[Keys.AMBIENT_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAmbientSoundscape(soundscape: AmbientSoundscape) {
        context.peaceDataStore.edit { it[Keys.AMBIENT_SOUNDSCAPE] = soundscape.name }
    }

    suspend fun setBubbleSpeed(speed: BubbleSpeed) {
        context.peaceDataStore.edit { it[Keys.BUBBLE_SPEED] = speed.name }
    }

    suspend fun setShowWordsClearly(showClearly: Boolean) {
        context.peaceDataStore.edit { it[Keys.SHOW_WORDS_CLEARLY] = showClearly }
    }

    suspend fun setReducedMotion(reduced: Boolean) {
        context.peaceDataStore.edit { it[Keys.REDUCED_MOTION] = reduced }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.peaceDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    val streakFlow: Flow<PeaceStreakState> = context.peaceDataStore.data.map { prefs ->
        PeaceStreakState(
            streakDays = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0),
            lastActiveEpochDay = prefs[Keys.LAST_ACTIVE_EPOCH_DAY] ?: -1L,
            popsToday = (prefs[Keys.POPS_TODAY] ?: 0).coerceAtLeast(0),
        )
    }

    suspend fun saveStreak(streak: PeaceStreakState) {
        context.peaceDataStore.edit { prefs ->
            prefs[Keys.STREAK_DAYS] = streak.streakDays
            prefs[Keys.LAST_ACTIVE_EPOCH_DAY] = streak.lastActiveEpochDay
            prefs[Keys.POPS_TODAY] = streak.popsToday
        }
    }

    suspend fun setThemeStyle(theme: PeaceThemeStyle) {
        context.peaceDataStore.edit { it[Keys.THEME_STYLE] = theme.name }
    }
}
