package com.bahoz.voyager.data.remote.dto

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CityCategorizationEngine
import com.bahoz.voyager.core.utils.RailwayNameFormatter
import com.bahoz.voyager.domain.models.Station
import com.google.gson.annotations.SerializedName

data class AreaDto(
    @SerializedName("name") val name: String,
    @SerializedName("adminLevel") val adminLevel: Double?,
    @SerializedName("default") val default: Boolean? = false,
    @SerializedName("unique") val unique: Boolean? = false
)

data class MatchDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lon") val lon: Double,
    @SerializedName("country") val country: String?,
    @SerializedName("score") val score: Double?,
    @SerializedName("importance") val importance: Double?,
    @SerializedName("type") val type: String?,
    @SerializedName("modes") val modes: List<String>? = null,
    @SerializedName("areas") val areas: List<AreaDto>? = emptyList()
) {
    fun toDomain(): Station {
        val formattedName = if (name.all { it.isUpperCase() || !it.isLetter() } || name.all { it.isLowerCase() || !it.isLetter() }) {
            RailwayNameFormatter.format(name)
        } else {
            name
        }

        val normStationName = CityCategorizationEngine.normalizeDiacritics(formattedName)

        // 1. Check if station name starts with or matches any area name across adminLevel 4, 6, 7, 8
        // (Handles multi-lingual / compound areas like "Bruxelles / Brussel")
        val matchingArea = areas?.filter { it.adminLevel in listOf(4.0, 6.0, 7.0, 8.0) }
            ?.mapNotNull { area ->
                val tokens = area.name.split("/").map { it.trim() }
                tokens.firstOrNull { token ->
                    val normToken = CityCategorizationEngine.normalizeDiacritics(token)
                    normToken.length >= 3 && (
                        normStationName == normToken ||
                        normStationName.startsWith("$normToken ") ||
                        normStationName.startsWith("$normToken-") ||
                        normStationName.startsWith("$normToken/")
                    )
                }
            }?.firstOrNull()

        // 2. Check major European city prefixes from CityAliasRegistry
        val majorCityPrefix = CityAliasRegistry.ALIAS_TO_NATIVE.entries
            .filter { it.key.length >= 4 }
            .sortedByDescending { it.key.length }
            .firstOrNull { entry ->
                val normAlias = CityCategorizationEngine.normalizeDiacritics(entry.key)
                normStationName.startsWith("$normAlias ") ||
                normStationName.startsWith("$normAlias-") ||
                normStationName.startsWith("$normAlias/") ||
                normStationName == normAlias
            }?.value

        val detectedCity = matchingArea
            ?: majorCityPrefix
            ?: areas?.firstOrNull { it.default == true || it.adminLevel == 8.0 }?.name
            ?: areas?.firstOrNull { it.adminLevel == 7.0 }?.name
            ?: areas?.firstOrNull { it.adminLevel == 6.0 }?.name

        val countryCode = country?.uppercase()
        val subtitleLocation = if (!detectedCity.isNullOrBlank() && !countryCode.isNullOrBlank()) {
            "$detectedCity, $countryCode"
        } else {
            detectedCity ?: countryCode
        }

        val aliases = (CityAliasRegistry.getAliases(detectedCity) + CityAliasRegistry.getAliases(formattedName))
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

        return Station(
            id = id,
            name = formattedName,
            cityName = detectedCity,
            countryCode = countryCode,
            latitude = lat,
            longitude = lon,
            importance = importance ?: score ?: 0.0,
            subtitleLocation = subtitleLocation,
            alternativeNames = aliases
        )
    }

    fun isPermissiveRailStop(): Boolean {
        if (modes.isNullOrEmpty()) return true

        val nonRailOnly = setOf("BUS", "COACH", "TRAM", "FERRY")
        val railModes = setOf(
            "RAIL",
            "HIGHSPEED_RAIL",
            "LONG_DISTANCE",
            "INTERREGIONAL_RAIL",
            "REGIONAL_RAIL",
            "SUBURBAN",
            "NIGHT_RAIL"
        )

        val upperModes = modes.map { it.uppercase() }

        if (upperModes.any { it in railModes }) return true

        if (upperModes.all { it in nonRailOnly }) return false

        return true
    }

    fun hasHeavyRailMode(): Boolean = isPermissiveRailStop()
}
