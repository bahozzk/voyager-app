package com.bahoz.voyager.core.utils

import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import java.util.Locale

object TransportModeFormatter {

    val NON_TRANSIT_MODES = setOf(
        "WALK",
        "WALKING",
        "FOOTPATH",
        "TRANSFER",
        "STATION_TRANSFER",
        "BICYCLE",
        "CAR"
    )

    /**
     * Determines whether a given leg represents an actual public transit ride rather than a walking transfer or footpath.
     */
    fun isTransitLeg(leg: Leg): Boolean {
        val m = leg.mode.trim().uppercase(Locale.ROOT)
        return m !in NON_TRANSIT_MODES
    }

    /**
     * Filters a list of legs to only transit legs (trains, buses, metros, trams, etc.).
     */
    fun filterTransitLegs(legs: List<Leg>): List<Leg> {
        return legs.filter { isTransitLeg(it) }
    }

    /**
     * Determines whether a mode represents heavy rail (high-speed, intercity, regional, suburban rail).
     */
    fun isRailMode(mode: String): Boolean {
        val m = mode.trim().uppercase(Locale.ROOT)
        return m in listOf(
            "RAIL", "TRAIN", "HIGHSPEED_RAIL", "HIGH_SPEED_RAIL", "HIGH_SPEED",
            "LONG_DISTANCE", "LONG_DISTANCE_RAIL", "REGIONAL_RAIL", "REGIONAL",
            "REGIONAL_FAST_RAIL", "SUBURBAN_RAIL", "SUBURBAN", "NIGHT_RAIL"
        )
    }

    /**
     * Determines whether a mode or service name corresponds to high-speed / long-distance express services.
     */
    fun isHighSpeedMode(mode: String, lineName: String?): Boolean {
        val m = mode.trim().uppercase(Locale.ROOT)
        if (m in listOf("HIGHSPEED_RAIL", "HIGH_SPEED_RAIL", "HIGH_SPEED", "LONG_DISTANCE", "LONG_DISTANCE_RAIL", "NIGHT_RAIL")) {
            return true
        }
        val line = (lineName ?: "").trim().uppercase(Locale.ROOT)
        return listOf(
            "AVE", "TGV", "ICE", "EUROSTAR", "THALYS", "FRECCIAROSSA",
            "FRECCIARGENTO", "ITALO", "OUIGO", "ALVIA", "AVANT",
            "EUROMED", "RAILJET", "FLIXTRAIN", "NIGHTJET", "IC", "EC"
        ).any { line.startsWith(it) || line.contains(" $it") || line.contains("$it ") }
    }

    /**
     * Selects the single primary transit leg for a journey:
     * - Filters out walking transfers and footpaths.
     * - For Train mode: highlights high-speed / mainline express trains (e.g. AVE 05273) if present;
     *   otherwise picks the first heavy rail leg, avoiding minor tram/metro/bus feeder legs.
     * - For Bus mode: picks the first coach/bus leg.
     */
    fun selectPrimaryTransitLeg(legs: List<Leg>, transportType: com.bahoz.voyager.domain.models.TransitMode): Leg? {
        val transitLegs = filterTransitLegs(legs)
        if (transitLegs.isEmpty()) return legs.firstOrNull()
        if (transitLegs.size == 1) return transitLegs.first()

        if (transportType == com.bahoz.voyager.domain.models.TransitMode.TRAIN) {
            val railLegs = transitLegs.filter { isRailMode(it.mode) }
            if (railLegs.isNotEmpty()) {
                val highSpeedLeg = railLegs.firstOrNull { isHighSpeedMode(it.mode, it.lineName) }
                return highSpeedLeg ?: railLegs.first()
            }
        }

        return transitLegs.first()
    }

    /**
     * Determines a clean, single human-readable display string identifying the primary transit service for a journey.
     * Always shows the single primary/flagship train or bus number (e.g. "AVE 05273" or "FlixBus N123"),
     * avoiding ugly multi-leg chaining when there are multiple transfers.
     *
     * Examples:
     * - Journey starting with Walk + AVE 05273 + Cercanías -> "AVE 05273"
     * - Direct bus: FlixBus N123 -> "FlixBus N123"
     * - Pure walking journey -> "Walk"
     * - Empty legs -> "Train" / "Bus"
     */
    fun formatJourneyIdentity(journey: Journey): String {
        val primaryLeg = selectPrimaryTransitLeg(journey.legs, journey.transportType)
            ?: return formatGenericMode(journey.transportType.name)

        val identity = formatTrainIdentity(primaryLeg.mode, primaryLeg.lineName, primaryLeg.tripShortName)
        return identity.ifBlank { formatGenericMode(journey.transportType.name) }
    }

    /**
     * Formats transport mode, route/line name, and train code dynamically purely from API data.
     * Examples:
     * - routeShortName = "AVE", tripShortName = "05273" -> "AVE 05273"
     * - routeShortName = "TER", tripShortName = "17510" -> "TER 17510"
     * - routeShortName = "Euromed", tripShortName = "01101" -> "Euromed 01101"
     * - routeShortName = null, tripShortName = "01371", mode = "REGIONAL_RAIL" -> "Regional Train 01371"
     * - routeShortName = null, tripShortName = null, mode = "REGIONAL_RAIL" -> "Regional Train"
     */
    fun formatTrainIdentity(mode: String, lineName: String?, tripShortName: String? = null): String {
        val cleanLineName = lineName?.trim()?.takeIf { it.isNotBlank() }
        val cleanTripName = tripShortName?.trim()?.takeIf { it.isNotBlank() }

        if (mode.equals("BUS", ignoreCase = true) ||
            mode.equals("COACH", ignoreCase = true) ||
            mode.equals("LONG_DISTANCE_BUS", ignoreCase = true)
        ) {
            val baseName = cleanLineName ?: "Bus"
            return if (cleanTripName != null && !cleanTripName.equals(baseName, ignoreCase = true)) {
                if (baseName.contains(cleanTripName, ignoreCase = true)) {
                    baseName
                } else {
                    "$baseName $cleanTripName"
                }
            } else {
                baseName
            }
        }

        if (cleanLineName != null) {
            return if (cleanTripName != null) {
                if (cleanLineName.contains(cleanTripName, ignoreCase = true)) {
                    cleanLineName
                } else {
                    "$cleanLineName $cleanTripName"
                }
            } else {
                cleanLineName
            }
        }

        val genericMode = formatGenericMode(mode)
        return if (cleanTripName != null) {
            "$genericMode $cleanTripName"
        } else {
            genericMode
        }
    }

    /**
     * Formats transport mode and route/line name into a human-readable train identifier.
     */
    fun format(mode: String, routeName: String?): String {
        val cleanRoute = routeName?.trim()?.takeIf { it.isNotBlank() }
        return cleanRoute ?: formatGenericMode(mode)
    }

    /**
     * Converts raw backend transit mode enums into clean, human-readable mode names without inventing brands.
     */
    fun formatGenericMode(mode: String): String {
        return when (mode.uppercase(Locale.ROOT)) {
            "RAIL", "TRAIN" -> "Train"
            "REGIONAL_RAIL", "REGIONAL", "REGIONAL_FAST_RAIL" -> "Regional Train"
            "HIGHSPEED_RAIL", "HIGH_SPEED_RAIL", "HIGH_SPEED" -> "High-Speed Train"
            "SUBURBAN_RAIL", "SUBURBAN" -> "Suburban Train"
            "LONG_DISTANCE", "LONG_DISTANCE_RAIL" -> "Long-Distance Train"
            "NIGHT_RAIL" -> "Night Train"
            "BUS", "COACH", "LONG_DISTANCE_BUS" -> "Bus"
            "TRAM" -> "Tram"
            "SUBWAY", "METRO" -> "Metro"
            "FERRY" -> "Ferry"
            "WALK", "WALKING", "FOOTPATH" -> "Walk"
            else -> mode.replace("_", " ")
                .lowercase(Locale.ROOT)
                .split(" ")
                .joinToString(" ") { word ->
                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                }
        }
    }
}

