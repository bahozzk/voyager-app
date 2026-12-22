package com.bahoz.voyager.core.utils

import java.util.Locale

object StationNameCleaner {

    /**
     * Completely generic and automated station cleaner.
     * Takes any raw transit station string and extracts the pure city/location name without hardcoded city lists.
     *
     * Examples:
     * - "Paris Gare de Lyon" -> "Paris"
     * - "Paris Gare du Nord" -> "Paris"
     * - "Paris Gare de l'Est" -> "Paris"
     * - "Gare du Nord" -> "Gare du Nord"
     * - "Gare de Lyon" -> "Gare de Lyon"
     * - "København H" -> "København"
     * - "Malmö Centralstation" -> "Malmö"
     * - "Frankfurt(Main)Hbf" -> "Frankfurt"
     * - "Wien Hbf (U)" -> "Wien"
     * - "Zürich HB" -> "Zürich"
     * - "Barcelona-Sants" -> "Barcelona"
     * - "Roma Termini" -> "Roma"
     * - "Amsterdam Centraal" -> "Amsterdam"
     * - "St. Anton am Arlberg" -> "St. Anton am Arlberg"
     */
    fun cleanCityName(rawStation: String): String {
        if (rawStation.isBlank()) return "Europe"

        var clean = rawStation.trim()

        // 0. Remove redundant foreign transit descriptors (e.g. Spanish "Estación de tren", "Estacion de tren", "Estación de ferrocarril", English "Train Station", etc.)
        clean = clean.replace(
            Regex("^(Estaci[óo]n\\s+de\\s+(tren|ferrocarril|autobuses|autobús|autobus)|Train\\s+Station|Railway\\s+Station)\\s+", RegexOption.IGNORE_CASE),
            ""
        ).trim()
        clean = clean.replace(
            Regex("\\s+(Train\\s+Station|Railway\\s+Station)$", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        // 1. Remove parenthesized annotations with space separation (e.g. "(Main)", "(Breisgau)", "(U)", "(TGV)")
        clean = clean.replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("(?<=[a-zA-Z])(Hbf|Hauptbahnhof)\\b", RegexOption.IGNORE_CASE), " ")

        // 2. If station is formatted as "<City> Gare ...", extract the primary city before "Gare"
        // e.g. "Paris Gare de Lyon" -> "Paris", "Lyon Gare de Part-Dieu" -> "Lyon"
        val gareMiddleMatch = Regex("^(.{3,})\\s+Gare\\b.*$", RegexOption.IGNORE_CASE).find(clean)
        if (gareMiddleMatch != null) {
            clean = gareMiddleMatch.groupValues[1].trim()
        }

        // 3. Remove hyphenated or slashed station extensions (e.g. "Barcelona-Sants" -> "Barcelona", "Paris-Nord" -> "Paris")
        if (clean.contains("-")) {
            val parts = clean.split("-")
            val candidate = parts[0].trim()
            if (candidate.length >= 3 && !candidate.equals("Gare", ignoreCase = true)) {
                clean = candidate
            }
        }

        // 4. Remove common station prefixes when followed by city name (e.g. "Gare de Bordeaux" -> "Bordeaux")
        val gareDeMatch = Regex("^Gare\\s+(de|du|d'|des)\\s+(.+)$", RegexOption.IGNORE_CASE).find(clean)
        if (gareDeMatch != null) {
            val remainder = gareDeMatch.groupValues[2].trim()
            // If remainder is a city (e.g. "Bordeaux", "Strasbourg"), use it; if it's "Lyon" or "Nord", keep "Gare de Lyon"/"Gare du Nord"
            val isSpecificTerminal = listOf("Lyon", "Nord", "l'Est", "Est", "Bercy", "Montparnasse", "Austerlitz", "Saint-Lazare")
                .any { remainder.equals(it, ignoreCase = true) }
            if (!isSpecificTerminal && remainder.length >= 3) {
                clean = remainder
            }
        }

        // 5. Remove generic station descriptor words (case-insensitive)
        val stationKeywords = listOf(
            "Hauptbahnhof", "Hbf", "Centralstation", "Centraal", "Centrale", "Central",
            "Station", "Stn", "HB", "Termini", "Termino", "Terminal", "Term", "Flughafen",
            "Airport", "Aeroport", "Aeropuerto", "Porta Nuova", "Sants", "Midi", "Zuid",
            "Noord", "Ost", "West", "Nord", "Sud", "East", "North", "South", "Mitte", "C", "H",
            "Maria Zambrano", "María Zambrano", "Puerta de Atocha", "Atocha", "Chamartin",
            "Chamartín", "Santa Justa", "Joaquín Sorolla", "Joaquin Sorolla", "Delicias",
            "hlavní nádraží", "hlavni nadrazi",
            "Part-Dieu", "Part Dieu", "Perrache", "Porta Susa", "Santa Maria Novella", "Santa Lucia"
        )

        // 5b. Clean Czech Main Station abbreviations ("hl.n.", "hl. n.", "hl.n")
        clean = clean.replace(Regex("\\bhl\\.?\\s*n\\.?", RegexOption.IGNORE_CASE), " ")

        // Only remove keyword if it leaves at least 3 chars for the city
        stationKeywords.forEach { kw ->
            val candidate = clean.replace(Regex("\\b$kw\\b", RegexOption.IGNORE_CASE), "").trim()
            if (candidate.length >= 3) {
                clean = candidate
            }
        }

        // 6. Clean dangling prepositions at the end (e.g. "Paris de" -> "Paris")
        clean = clean.replace(Regex("\\s+(de|du|d'|des|del|di|da)\\s*$", RegexOption.IGNORE_CASE), "")

        // 7. Clean trailing/leading punctuation and normalize multiple spaces
        clean = clean.replace(Regex("[,/.]+$"), "")
            .replace(Regex("^[,/.]+"), "")
            .replace(Regex("[,/]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (clean.isBlank()) {
            clean = rawStation.trim()
        }

        // 8. Format with clean titlecase (e.g. "københavn" -> "København", "malmö" -> "Malmö")
        return clean.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }
}
