package com.bahoz.voyager.domain.repository

import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.SurfaceMode
import com.bahoz.voyager.domain.models.UserSettings
import com.bahoz.voyager.domain.models.VoyagerAccentTheme
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val userSettings: Flow<UserSettings>
    suspend fun setTheme(theme: AppTheme)
    suspend fun setPureBlackOled(enabled: Boolean)
    suspend fun setSurfaceMode(mode: SurfaceMode)
    suspend fun setAccentTheme(accent: VoyagerAccentTheme)
    suspend fun setLanguage(language: String)
    suspend fun setTimeFormat24h(enabled: Boolean)
    suspend fun setAvoidSeatReservations(enabled: Boolean)
    suspend fun setRelaxedTransfers(enabled: Boolean)
    suspend fun setPushNotifications(enabled: Boolean)
}
