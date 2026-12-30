package com.bahoz.voyager.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.SurfaceMode
import com.bahoz.voyager.domain.models.UserSettings
import com.bahoz.voyager.domain.models.VoyagerAccentTheme
import com.bahoz.voyager.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "voyager_user_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingsRepository {

    private object PreferencesKeys {
        val THEME = stringPreferencesKey("app_theme")
        val PURE_BLACK_OLED = booleanPreferencesKey("pure_black_oled")
        val SURFACE_MODE = stringPreferencesKey("surface_mode")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val LANGUAGE = stringPreferencesKey("app_language")
        val IS_24_HOUR_FORMAT = booleanPreferencesKey("is_24_hour_format")
        val AVOID_SEAT_RESERVATIONS = booleanPreferencesKey("avoid_seat_reservations")
        val RELAXED_TRANSFERS = booleanPreferencesKey("relaxed_transfers")
        val PUSH_NOTIFICATIONS = booleanPreferencesKey("push_notifications")
    }

    override val userSettings: Flow<UserSettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val themeString = preferences[PreferencesKeys.THEME] ?: AppTheme.DARK.name
            val theme = runCatching { AppTheme.valueOf(themeString) }.getOrDefault(AppTheme.DARK)
            val pureBlackOled = preferences[PreferencesKeys.PURE_BLACK_OLED] ?: false

            val surfaceModeString = preferences[PreferencesKeys.SURFACE_MODE]
            val surfaceMode = if (surfaceModeString != null) {
                runCatching { SurfaceMode.valueOf(surfaceModeString) }.getOrDefault(
                    if (pureBlackOled) SurfaceMode.OLED_BLACK else if (theme == AppTheme.LIGHT) SurfaceMode.LIGHT else SurfaceMode.DARK_CHARCOAL
                )
            } else {
                if (pureBlackOled) SurfaceMode.OLED_BLACK else if (theme == AppTheme.LIGHT) SurfaceMode.LIGHT else SurfaceMode.DARK_CHARCOAL
            }

            val accentThemeString = preferences[PreferencesKeys.ACCENT_THEME] ?: VoyagerAccentTheme.AUTUMN_SUNSET.name
            val accentTheme = runCatching { VoyagerAccentTheme.valueOf(accentThemeString) }.getOrDefault(VoyagerAccentTheme.AUTUMN_SUNSET)

            val language = preferences[PreferencesKeys.LANGUAGE] ?: "system"
            val is24HourFormat = preferences[PreferencesKeys.IS_24_HOUR_FORMAT] ?: true
            val avoidSeatReservations = preferences[PreferencesKeys.AVOID_SEAT_RESERVATIONS] ?: false
            val relaxedTransfers = preferences[PreferencesKeys.RELAXED_TRANSFERS] ?: false
            val pushNotifications = preferences[PreferencesKeys.PUSH_NOTIFICATIONS] ?: true

            UserSettings(
                theme = theme,
                pureBlackOled = pureBlackOled,
                surfaceMode = surfaceMode,
                accentTheme = accentTheme,
                language = language,
                is24HourFormat = is24HourFormat,
                avoidSeatReservations = avoidSeatReservations,
                relaxedTransfers = relaxedTransfers,
                pushNotifications = pushNotifications
            )
        }

    override suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME] = theme.name
            val derivedSurface = when (theme) {
                AppTheme.LIGHT -> SurfaceMode.LIGHT
                AppTheme.DARK -> if (preferences[PreferencesKeys.PURE_BLACK_OLED] == true) SurfaceMode.OLED_BLACK else SurfaceMode.DARK_CHARCOAL
                AppTheme.SYSTEM -> SurfaceMode.DARK_CHARCOAL
            }
            preferences[PreferencesKeys.SURFACE_MODE] = derivedSurface.name
        }
    }

    override suspend fun setPureBlackOled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.PURE_BLACK_OLED] = enabled
            if (enabled) {
                preferences[PreferencesKeys.THEME] = AppTheme.DARK.name
                preferences[PreferencesKeys.SURFACE_MODE] = SurfaceMode.OLED_BLACK.name
            } else {
                val currentSurface = preferences[PreferencesKeys.SURFACE_MODE]
                if (currentSurface == SurfaceMode.OLED_BLACK.name) {
                    preferences[PreferencesKeys.SURFACE_MODE] = SurfaceMode.DARK_CHARCOAL.name
                }
            }
        }
    }

    override suspend fun setSurfaceMode(mode: SurfaceMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SURFACE_MODE] = mode.name
            when (mode) {
                SurfaceMode.LIGHT -> {
                    preferences[PreferencesKeys.THEME] = AppTheme.LIGHT.name
                    preferences[PreferencesKeys.PURE_BLACK_OLED] = false
                }
                SurfaceMode.DARK_CHARCOAL -> {
                    preferences[PreferencesKeys.THEME] = AppTheme.DARK.name
                    preferences[PreferencesKeys.PURE_BLACK_OLED] = false
                }
                SurfaceMode.OLED_BLACK -> {
                    preferences[PreferencesKeys.THEME] = AppTheme.DARK.name
                    preferences[PreferencesKeys.PURE_BLACK_OLED] = true
                }
            }
        }
    }

    override suspend fun setAccentTheme(accent: VoyagerAccentTheme) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ACCENT_THEME] = accent.name
        }
    }

    override suspend fun setLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANGUAGE] = language
        }
    }

    override suspend fun setTimeFormat24h(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_24_HOUR_FORMAT] = enabled
        }
    }

    override suspend fun setAvoidSeatReservations(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AVOID_SEAT_RESERVATIONS] = enabled
        }
    }

    override suspend fun setRelaxedTransfers(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.RELAXED_TRANSFERS] = enabled
        }
    }

    override suspend fun setPushNotifications(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.PUSH_NOTIFICATIONS] = enabled
        }
    }
}
