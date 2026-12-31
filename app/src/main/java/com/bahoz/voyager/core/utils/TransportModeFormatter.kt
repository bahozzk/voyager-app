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

        val identity = formatTrainIdentity(primaryLeg.mode, primaryLeg.lineName, primaryLeg.tripShortName, primaryLeg.agencyName)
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
    private val PAREN_LINE_REGEX = Regex("""^([A-Za-zÀ-ÖØ-öø-ÿ]+\s*\d+)\s*\(([^)]+)\)$""")
    private val DIGITS_ONLY_REGEX = Regex("""^\d+$""")
    private val MULTI_ZERO_DIGITS_REGEX = Regex("""^0{2,}\d+$""")
    private val UK_ATOC_SERVICE_ID_REGEX = Regex("""^[A-Z]{2}\d{6}$""")
    private val RER_LETTER_REGEX = Regex("""^(?:RER\s*)?([A-E])(?:\s+\d[\d\-]*|\s|$)""", RegexOption.IGNORE_CASE)
    private val RER_EXPLICIT_REGEX = Regex("""^RER\s*([A-E])(?:\s|\d|$)""", RegexOption.IGNORE_CASE)
    private val RER_MISSION_CODE_REGEX = Regex("""^[A-Za-z]{4}\d{0,2}$""")

    fun extractRerLine(agencyName: String?, lineName: String?): String? {
        val a = agencyName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val l = lineName?.trim().orEmpty()
        if (l.isEmpty()) return null
        RER_EXPLICIT_REGEX.find(l)?.groupValues?.get(1)?.let { return it.uppercase(Locale.ROOT) }
        if (a == "rer" || a.startsWith("rer ") || "ratp" in a) {
            RER_LETTER_REGEX.find(l)?.groupValues?.get(1)?.let { return it.uppercase(Locale.ROOT) }
        }
        return null
    }

    fun isRerMissionCode(agencyName: String?, lineName: String?, headsign: String?): Boolean {
        if (extractRerLine(agencyName, lineName) == null) return false
        val hs = headsign?.trim().orEmpty()
        return RER_MISSION_CODE_REGEX.matches(hs)
    }

    fun formatTrainIdentity(mode: String, lineName: String?, tripShortName: String? = null, agencyName: String? = null): String {
        extractRerLine(agencyName, lineName)?.let { return "RER $it" }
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

        val normalizedTripName = cleanTripName?.takeUnless {
            cleanLineName != null && UK_ATOC_SERVICE_ID_REGEX.matches(it.uppercase(Locale.ROOT))
        }

        if (cleanLineName != null) {
            if (UK_ATOC_SERVICE_ID_REGEX.matches(cleanLineName.uppercase(Locale.ROOT))) {
                val cleanAgency = agencyName?.trim()?.takeIf { it.isNotBlank() }
                if (cleanAgency != null) return cleanAgency
            }

            PAREN_LINE_REGEX.matchEntire(cleanLineName)?.let { match ->
                val base = match.groupValues[1].trim()
                val inner = match.groupValues[2].trim()
                if (DIGITS_ONLY_REGEX.matches(inner)) {
                    val innerTrimmed = inner.trimStart('0').ifEmpty { "0" }
                    val tripTrimmed = normalizedTripName?.trimStart('0')?.ifEmpty { "0" }
                    if (normalizedTripName == null || (DIGITS_ONLY_REGEX.matches(normalizedTripName) && innerTrimmed == tripTrimmed)) {
                        return "$base $innerTrimmed"
                    }
                }
            }

            return if (normalizedTripName != null) {
                val isSameNumeric = DIGITS_ONLY_REGEX.matches(normalizedTripName) &&
                    Regex("""\b0*${Regex.escape(normalizedTripName.trimStart('0').ifEmpty { "0" })}\b""").containsMatchIn(cleanLineName)
                if (cleanLineName.contains(normalizedTripName, ignoreCase = true) || isSameNumeric) {
                    cleanLineName
                } else {
                    val displayTrip = if (MULTI_ZERO_DIGITS_REGEX.matches(normalizedTripName)) {
                        normalizedTripName.trimStart('0').ifEmpty { "0" }
                    } else {
                        normalizedTripName
                    }
                    "$cleanLineName $displayTrip"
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

