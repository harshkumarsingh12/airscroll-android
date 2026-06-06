package com.example.auto_scroll.data.repository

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
import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.Sensitivity
import com.example.auto_scroll.util.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = Constants.SETTINGS_DATASTORE,
)

/**
 * Persists [AppSettings] via Jetpack DataStore (Preferences). Exposes a reactive
 * [settings] flow and granular suspend setters used by the Settings screen.
 */
class SettingsRepository(
    private val context: Context,
) {
    private object Keys {
        val OPEN_PALM = booleanPreferencesKey("open_palm_enabled")
        val THUMBS_UP = booleanPreferencesKey("thumbs_up_enabled")
        val SWIPE_UP = booleanPreferencesKey("swipe_up_enabled")
        val VICTORY = booleanPreferencesKey("victory_enabled")
        val SENSITIVITY = stringPreferencesKey("sensitivity")
        val COOLDOWN = longPreferencesKey("cooldown_ms")
        val CUSTOM_STABILITY = intPreferencesKey("custom_stability_frames")
        val CUSTOM_SWIPE_DISTANCE = floatPreferencesKey("custom_swipe_distance")
        val CUSTOM_SWIPE_VELOCITY = floatPreferencesKey("custom_swipe_velocity")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val default = AppSettings()
        AppSettings(
            openPalmEnabled = p[Keys.OPEN_PALM] ?: default.openPalmEnabled,
            thumbsUpEnabled = p[Keys.THUMBS_UP] ?: default.thumbsUpEnabled,
            swipeUpEnabled = p[Keys.SWIPE_UP] ?: default.swipeUpEnabled,
            victoryEnabled = p[Keys.VICTORY] ?: default.victoryEnabled,
            sensitivity = p[Keys.SENSITIVITY]?.let {
                runCatching { Sensitivity.valueOf(it) }.getOrNull()
            } ?: default.sensitivity,
            cooldownMs = p[Keys.COOLDOWN] ?: default.cooldownMs,
            customStabilityFrames = p[Keys.CUSTOM_STABILITY] ?: default.customStabilityFrames,
            customSwipeDistance = p[Keys.CUSTOM_SWIPE_DISTANCE] ?: default.customSwipeDistance,
            customSwipeVelocity = p[Keys.CUSTOM_SWIPE_VELOCITY] ?: default.customSwipeVelocity,
        )
    }

    suspend fun setGestureEnabled(type: GestureType, enabled: Boolean) {
        val key = when (type) {
            GestureType.OPEN_PALM -> Keys.OPEN_PALM
            GestureType.THUMBS_UP -> Keys.THUMBS_UP
            GestureType.SWIPE_UP -> Keys.SWIPE_UP
            GestureType.VICTORY -> Keys.VICTORY
            GestureType.CLOSED_FIST, GestureType.NONE -> return
        }
        context.dataStore.edit { it[key] = enabled }
    }

    suspend fun setSensitivity(sensitivity: Sensitivity) {
        context.dataStore.edit { it[Keys.SENSITIVITY] = sensitivity.name }
    }

    suspend fun setCooldownMs(cooldownMs: Long) {
        context.dataStore.edit { it[Keys.COOLDOWN] = cooldownMs }
    }

    suspend fun setCustomSensitivity(stabilityFrames: Int, swipeDistance: Float, swipeVelocity: Float) {
        context.dataStore.edit {
            it[Keys.SENSITIVITY] = Sensitivity.CUSTOM.name
            it[Keys.CUSTOM_STABILITY] = stabilityFrames
            it[Keys.CUSTOM_SWIPE_DISTANCE] = swipeDistance
            it[Keys.CUSTOM_SWIPE_VELOCITY] = swipeVelocity
        }
    }
}
