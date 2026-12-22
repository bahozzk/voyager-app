package com.bahoz.voyager.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Auth : Route

    @Serializable
    data object Home : Route

    @Serializable
    data object Planner : Route

    @Serializable
    data object Profile : Route

    @Serializable
    data object Search : Route

    @Serializable
    data object Results : Route

    @Serializable
    data object Details : Route

    @Serializable
    data class TripDetails(val tripId: Long) : Route

    // Profile & Settings sub-routes
    @Serializable
    data object ProfileDetails : Route

    @Serializable
    data object ThemeSettings : Route

    @Serializable
    data object LanguageSettings : Route

    @Serializable
    data object TravelRoutingSettings : Route

    @Serializable
    data object PassSettings : Route

    @Serializable
    data object OfflineSettings : Route

    @Serializable
    data object HelpCenter : Route

    @Serializable
    data object About : Route
}
