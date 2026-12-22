package com.bahoz.voyager.core.utils

object FlixbusSanitizer {

    /**
     * Sanitizes complex station names (e.g. "Grenoble - Bus Station", "München Hauptbahnhof", "Paris (Gare de Lyon)")
     * into pure city names recognized by the Flixbus Autocomplete API.
     */
    fun sanitizeCityNameForFlixbus(stationName: String): String {
        // Split by delimiter characters or major station prefixes/suffixes
        val firstPart = stationName
            .split("-", "(", "/", ",", " Hbf", " Hauptbahnhof", " Central Station", " Gare")
            .firstOrNull() ?: stationName

        return firstPart
            .replace(Regex("(?i)\\b(gare routi[eè]re|gare de [^,]+|gare du [^,]+|gare|bus station|bus stop|station|busbahnhof|zob|autostation|terminal|estaci[oó]n.*)\\b"), "")
            .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), "")
            .trim()
            .ifBlank { stationName.trim() }
    }
}
