package com.bahoz.voyager.core.utils

import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import java.text.Normalizer
import java.util.Locale

object CityAliasRegistry {

    val ALIAS_TO_NATIVE: Map<String, String> = mapOf(
        "milan" to "Milano",
        "milano" to "Milano",
        "rome" to "Roma",
        "roma" to "Roma",
        "florence" to "Firenze",
        "firenze" to "Firenze",
        "venice" to "Venezia",
        "venise" to "Venezia",
        "venezia" to "Venezia",
        "naples" to "Napoli",
        "napoli" to "Napoli",
        "turin" to "Torino",
        "torino" to "Torino",
        "genoa" to "Genova",
        "genes" to "Genova",
        "genova" to "Genova",
        "vienna" to "Wien",
        "vienne" to "Wien",
        "wien" to "Wien",
        "cologne" to "Köln",
        "koln" to "Köln",
        "koeln" to "Köln",
        "munich" to "München",
        "munchen" to "München",
        "muenchen" to "München",
        "nuremberg" to "Nürnberg",
        "nurnberg" to "Nürnberg",
        "nuernberg" to "Nürnberg",
        "frankfurt" to "Frankfurt am Main",
        "frankfurt am main" to "Frankfurt am Main",
        "brussels" to "Bruxelles",
        "bruxelles" to "Bruxelles",
        "brussel" to "Bruxelles",
        "antwerp" to "Antwerpen",
        "anvers" to "Antwerpen",
        "antwerpen" to "Antwerpen",
        "bruges" to "Brugge",
        "brugge" to "Brugge",
        "ghent" to "Gent",
        "gand" to "Gent",
        "gent" to "Gent",
        "liege" to "Liège",
        "luik" to "Liège",
        "prague" to "Praha",
        "prag" to "Praha",
        "praha" to "Praha",
        "warsaw" to "Warszawa",
        "varsovie" to "Warszawa",
        "warszawa" to "Warszawa",
        "krakow" to "Kraków",
        "cracovie" to "Kraków",
        "lisbon" to "Lisboa",
        "lisbonne" to "Lisboa",
        "lisboa" to "Lisboa",
        "seville" to "Sevilla",
        "sevilla" to "Sevilla",
        "geneva" to "Genève",
        "geneve" to "Genève",
        "zurich" to "Zürich",
        "zuerich" to "Zürich",
        "basel" to "Basel",
        "bale" to "Basel",
        "lucerne" to "Luzern",
        "luzern" to "Luzern",
        "copenhagen" to "København",
        "copenhague" to "København",
        "kobenhavn" to "København",
        "thessaloniki" to "Thessaloniki",
        "salonika" to "Thessaloniki",
        "athens" to "Athina",
        "athenes" to "Athina",
        "london" to "London",
        "londres" to "London",
        "paris" to "Paris",
        "lyon" to "Lyon",
        "amsterdam" to "Amsterdam",
        "berlin" to "Berlin",
        "hamburg" to "Hamburg",
        "madrid" to "Madrid",
        "barcelona" to "Barcelona"
    )

    fun getAliases(cityName: String?): Set<String> {
        if (cityName.isNullOrBlank()) return emptySet()
        val norm = CityCategorizationEngine.normalizeDiacriticsAndPunctuation(cityName.trim())
        val canonical = ALIAS_TO_NATIVE[norm] ?: cityName.trim()
        val normCanonical = CityCategorizationEngine.normalizeDiacriticsAndPunctuation(canonical)
        val matched = ALIAS_TO_NATIVE.entries
            .filter { CityCategorizationEngine.normalizeDiacriticsAndPunctuation(it.value) == normCanonical }
            .map { it.key }
            .toMutableSet()
        matched.add(norm)
        matched.add(normCanonical)
        return matched.filter { it.isNotBlank() }.toSet()
    }

    fun getAliasesForQuery(query: String): Set<String> {
        val normQ = CityCategorizationEngine.normalizeDiacriticsAndPunctuation(query.trim())
        if (normQ.isBlank()) return emptySet()

        val direct = getAliases(normQ)
        val result = direct.toMutableSet()
        result.add(normQ)

        if (normQ.length >= 3) {
            val matchedCanonicals = ALIAS_TO_NATIVE.entries
                .filter { it.key.startsWith(normQ) }
                .map { it.value }
                .toSet()
            matchedCanonicals.forEach { canonical ->
                result.addAll(getAliases(canonical))
            }
        }
        return result
    }

    fun resolveQueryForApi(query: String): String {
        val norm = CityCategorizationEngine.normalizeDiacriticsAndPunctuation(query.trim())
        return ALIAS_TO_NATIVE[norm] ?: query.trim()
    }
}

object StationNameBeautifier {
    private val CANONICAL_MAPPINGS: Map<String, String> = mapOf(
        "paris-est" to "Paris Gare de l'Est",
        "paris est" to "Paris Gare de l'Est",
        "paris nord" to "Paris Gare du Nord",
        "paris-nord" to "Paris Gare du Nord",
        "paris-gare-de-lyon" to "Paris Gare de Lyon",
        "paris gare de lyon hall 1 - 2" to "Paris Gare de Lyon",
        "paris-montparnasse" to "Paris Gare Montparnasse",
        "paris montparnasse" to "Paris Gare Montparnasse",
        "paris-bercy" to "Paris Gare de Bercy",
        "paris bercy" to "Paris Gare de Bercy",
        "paris gare de bercy" to "Paris Gare de Bercy",
        "paris-austerlitz" to "Paris Gare d'Austerlitz",
        "paris austerlitz" to "Paris Gare d'Austerlitz",
        "gare de paris saint-lazare" to "Paris Gare Saint-Lazare",
        "paris-saint-lazare" to "Paris Gare Saint-Lazare",
        "paris saint-lazare" to "Paris Gare Saint-Lazare",
        "aeroport charles de gaulle 2 tgv" to "Aéroport Charles de Gaulle (CDG) TGV",
        "aeroport charles-de-gaulle 2 tgv" to "Aéroport Charles de Gaulle (CDG) TGV",
        "aeroport c. de gaulle 2 tgv" to "Aéroport Charles de Gaulle (CDG) TGV",
        "aeroport cdg 2 tgv" to "Aéroport Charles de Gaulle (CDG) TGV",
        "berlin hbf" to "Berlin Hauptbahnhof",
        "wien hbf" to "Wien Hauptbahnhof",
        "zurich hb" to "Zürich HB",
        "praha hl.n." to "Praha hlavní nádraží",
        "amsterdam cs" to "Amsterdam Centraal",
        "madrid puerta de atocha" to "Madrid Puerta de Atocha - Almudena Grandes",
        "madrid-puerta de atocha" to "Madrid Puerta de Atocha - Almudena Grandes",
        "madrid-chamartin" to "Madrid-Chamartín-Clara Campoamor",
        "madrid chamartin" to "Madrid-Chamartín-Clara Campoamor",
        "barcelona-sants" to "Barcelona Sants"
    )

    fun beautify(name: String): String {
        val norm = CityCategorizationEngine.normalizeDiacritics(name)
        return CANONICAL_MAPPINGS[norm] ?: name
    }
}


object CityCategorizationEngine {

    val EUROPEAN_COUNTRY_CODES: Set<String> = setOf(
        "FR", "DE", "IT", "ES", "CH", "AT", "NL", "BE", "LU", "GB", "IE", "PT",
        "PL", "CZ", "SK", "HU", "SI", "HR", "BA", "RS", "ME", "MK", "GR", "BG",
        "RO", "TR", "DK", "SE", "NO", "FI", "EE", "LV", "LT",
        "MC", "AD", "SM", "VA", "LI", "IS", "AL", "XK", "MD", "UA"
    )

    fun isEuropeanCountry(countryCode: String?): Boolean {
        if (countryCode.isNullOrBlank()) return true
        return countryCode.uppercase() in EUROPEAN_COUNTRY_CODES
    }

    fun normalizeDiacritics(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("ø", "o")
            .replace("Ø", "O")
            .replace("æ", "ae")
            .replace("Æ", "AE")
            .replace("œ", "oe")
            .replace("Œ", "OE")
            .replace("ß", "ss")
            .replace("ł", "l")
            .replace("Ł", "L")
            .replace("ı", "i")
            .replace("İ", "I")
            .replace("đ", "d")
            .replace("Đ", "D")
            .lowercase(Locale.ROOT)
            .trim()
    }

    fun normalizeDiacriticsAndPunctuation(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("ø", "o")
            .replace("Ø", "O")
            .replace("æ", "ae")
            .replace("Æ", "AE")
            .replace("œ", "oe")
            .replace("Œ", "OE")
            .replace("ß", "ss")
            .replace("ł", "l")
            .replace("Ł", "L")
            .replace("ı", "i")
            .replace("İ", "I")
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace(Regex("[/\\-,.()]+"), " ")
            .lowercase(Locale.ROOT)
            .trim()
    }

    fun tokenize(text: String): List<String> {
        return normalizeDiacriticsAndPunctuation(text)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    fun isMatch(
        stationName: String,
        cityName: String?,
        alternativeNames: List<String> = emptyList(),
        normQ: String
    ): Boolean {
        val cleanQ = normalizeDiacriticsAndPunctuation(normQ)
        if (cleanQ.isBlank()) return true

        val queryVariants = CityAliasRegistry.getAliasesForQuery(cleanQ)

        val cleanStation = normalizeDiacriticsAndPunctuation(stationName)
        val cleanCity = normalizeDiacriticsAndPunctuation(cityName.orEmpty())
        val stationTokens = tokenize(stationName)
        val cityTokens = tokenize(cityName.orEmpty())

        val cityAliases = (CityAliasRegistry.getAliases(cityName) + CityAliasRegistry.getAliases(extractCityFromStationName(stationName)))
            .map { normalizeDiacriticsAndPunctuation(it) }
            .filter { it.isNotBlank() }
        val allAlternatives = (alternativeNames + cityAliases).distinct()

        for (q in queryVariants) {
            // 1. Any individual word/token in the station name starts with the query variant
            if (stationTokens.any { it.startsWith(q) }) return true

            // 2. Any word in the station's cityName starts with the query variant
            if (cityTokens.any { it.startsWith(q) }) return true

            // 3. The query variant is a substring of the station name or city name
            if (cleanStation.contains(q) || (cleanCity.isNotBlank() && cleanCity.contains(q))) return true

            // 4. Any alternative name starts with or contains query variant
            for (alt in allAlternatives) {
                val altTokens = tokenize(alt)
                val cleanAlt = normalizeDiacriticsAndPunctuation(alt)
                if (altTokens.any { it.startsWith(q) } || cleanAlt.contains(q)) return true
            }
        }

        return false
    }

    fun extractCityFromStationName(name: String): String {
        return name
            .substringBefore(" - ")
            .substringBefore(" (")
            .substringBefore(", ")
            .substringBefore(" / ")
            .trim()
    }

    fun scoreStation(
        stationName: String,
        cityName: String?,
        importance: Double,
        normQ: String,
        alternativeNames: List<String> = emptyList()
    ): Double {
        val cleanQ = normalizeDiacriticsAndPunctuation(normQ)
        val baseImportance = if (importance > 5.0) importance else importance * 5000.0

        if (cleanQ.isBlank()) {
            return baseImportance
        }

        val queryVariants = CityAliasRegistry.getAliasesForQuery(cleanQ)
        val cleanStation = normalizeDiacriticsAndPunctuation(stationName)
        val cleanCity = normalizeDiacriticsAndPunctuation(cityName.orEmpty())
        val stationTokens = tokenize(stationName)
        val cityTokens = tokenize(cityName.orEmpty())

        val cityAliases = (CityAliasRegistry.getAliases(cityName) + CityAliasRegistry.getAliases(extractCityFromStationName(stationName)))
            .map { normalizeDiacriticsAndPunctuation(it) }
            .filter { it.isNotBlank() }
        val allAlternatives = (alternativeNames + cityAliases).distinct()

        var maxMatchPoints = 0.0

        for (q in queryVariants) {
            var points = 0.0
            // 1. Exact Prefix Match (+1000 points): City or station name starts with query
            val isExactPrefix = cleanStation.startsWith(q) || (cleanCity.isNotBlank() && cleanCity.startsWith(q)) ||
                    allAlternatives.any { it.startsWith(q) }
            if (isExactPrefix) {
                points = 1000.0
            } else {
                // 2. Token prefix match (+600 points): query matches start of a token
                val isTokenPrefix = stationTokens.any { it.startsWith(q) } ||
                        cityTokens.any { it.startsWith(q) } ||
                        allAlternatives.any { alt -> tokenize(alt).any { it.startsWith(q) } }

                if (isTokenPrefix) {
                    points = 600.0
                } else {
                    // 3. Substring match (+300 points)
                    val isSubstring = cleanStation.contains(q) ||
                            (cleanCity.isNotBlank() && cleanCity.contains(q)) ||
                            allAlternatives.any { normalizeDiacriticsAndPunctuation(it).contains(q) }

                    if (isSubstring) {
                        points = 300.0
                    }
                }
            }
            if (points > maxMatchPoints) {
                maxMatchPoints = points
            }
        }

        return maxMatchPoints + baseImportance
    }

    fun haversineDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }

    fun shouldMergeStations(st1: Station, st2: Station, maxDistanceMeters: Double = 750.0): Boolean {
        if (st1.latitude == 0.0 || st1.longitude == 0.0 || st2.latitude == 0.0 || st2.longitude == 0.0) return false
        val dist = haversineDistanceMeters(st1.latitude, st1.longitude, st2.latitude, st2.longitude)
        if (dist > maxDistanceMeters) return false

        // Very close (< 100m) is always the same physical station node in GTFS
        if (dist <= 100.0) return true

        val clean1 = normalizeDiacriticsAndPunctuation(st1.name)
        val clean2 = normalizeDiacriticsAndPunctuation(st2.name)

        // Exact name match after punctuation removal (e.g. "Amsterdam, Centraal" vs "Amsterdam Centraal")
        if (clean1 == clean2) return true

        // One name contains the other (e.g. "Bruxelles-Midi / Brussel-Zuid" contains "Bruxelles Midi")
        val tokens1 = tokenize(st1.name).toSet()
        val tokens2 = tokenize(st2.name).toSet()
        if (tokens1.containsAll(tokens2) || tokens2.containsAll(tokens1)) return true

        // Check shared distinctive terminal words (excluding stop words and city names)
        val stopWords = setOf("gare", "station", "de", "du", "la", "le", "des", "der", "die", "das", "the", "en", "di", "del")
        val cityTokens = (tokenize(st1.cityName.orEmpty()) + tokenize(st2.cityName.orEmpty())).toSet()
        val terminalTokens1 = tokens1 - stopWords - cityTokens
        val terminalTokens2 = tokens2 - stopWords - cityTokens

        val sharedTerminal = terminalTokens1.intersect(terminalTokens2)
        if (sharedTerminal.isNotEmpty()) {
            return true
        }

        // Stem matching (e.g. "terminal" and "termino" share prefix "termin")
        return terminalTokens1.any { t1 ->
            terminalTokens2.any { t2 ->
                t1.length >= 5 && t2.length >= 5 && (t1.startsWith(t2.take(5)) || t2.startsWith(t1.take(5)))
            }
        }
    }

    fun deduplicateGeoNearby(stations: List<Station>, maxDistanceMeters: Double = 750.0): List<Station> {
        val result = mutableListOf<Station>()

        for (station in stations) {
            val existingIndex = result.indexOfFirst { existing ->
                shouldMergeStations(existing, station, maxDistanceMeters)
            }

            if (existingIndex == -1) {
                result.add(station)
            } else {
                val existing = result[existingIndex]
                // Keep the entry with higher importance score (or longer name containing bilingual slashes)
                val preferExisting = when {
                    existing.name.contains("/") && !station.name.contains("/") -> true
                    !existing.name.contains("/") && station.name.contains("/") -> false
                    existing.importance > station.importance -> true
                    station.importance > existing.importance -> false
                    else -> existing.name.length >= station.name.length
                }

                val winner = if (preferExisting) existing else station
                val loser = if (preferExisting) station else existing

                val mergedAlternatives = (winner.alternativeNames + loser.alternativeNames + loser.name)
                    .filter { it.isNotBlank() && !it.equals(winner.name, ignoreCase = true) }
                    .distinct()

                result[existingIndex] = winner.copy(
                    importance = maxOf(winner.importance, loser.importance),
                    alternativeNames = mergedAlternatives
                )
            }
        }

        return result
    }

    fun resolveGroupingCity(
        station: Station,
        query: String,
        allCityCandidates: Set<String>
    ): String {
        val normQuery = normalizeDiacritics(query.trim())
        val normName = normalizeDiacritics(station.name)
        val canonicalQuery = CityAliasRegistry.resolveQueryForApi(query)
        val normCanonicalQuery = normalizeDiacritics(canonicalQuery)

        // 1. If station name starts with or matches the full query or known city aliases
        // (e.g. query "bruxelles" matching "Bruxelles-Midi" or query "bruxelles" matching "Brussels-North")
        if (normQuery.length >= 3) {
            val cityAliases = (CityAliasRegistry.getAliases(query) + normQuery + normCanonicalQuery)
                .map { normalizeDiacritics(it) }
                .filter { it.length >= 3 }
                .distinct()

            val aliasMatchesStation = cityAliases.any { nq ->
                normName == nq ||
                        normName.startsWith("$nq ") ||
                        normName.startsWith("$nq-") ||
                        normName.startsWith("$nq/") ||
                        normName.startsWith("$nq,") ||
                        normName.startsWith("$nq(")
            }

            if (aliasMatchesStation) {
                // If allCityCandidates has a candidate matching the alias (e.g. "Brussels" in FlixBus), prefer it
                val candidateCity = allCityCandidates.firstOrNull { cand ->
                    cityAliases.contains(normalizeDiacritics(cand))
                }
                return candidateCity ?: canonicalQuery
            }
        }

        // 2. Check all candidate cities as prefix of station name
        val matchingPrefixCity = allCityCandidates
            .filter { it.length >= 3 }
            .sortedByDescending { it.length }
            .firstOrNull { candidate ->
                val normCand = normalizeDiacritics(candidate)
                normName == normCand ||
                        normName.startsWith("$normCand ") ||
                        normName.startsWith("$normCand-") ||
                        normName.startsWith("$normCand,") ||
                        normName.startsWith("$normCand(") ||
                        normName.startsWith("$normCand/")
            }

        if (matchingPrefixCity != null) {
            return matchingPrefixCity
        }

        // 3. Fall back to station's explicit cityName if available
        if (!station.cityName.isNullOrBlank()) {
            return station.cityName
        }

        return extractCityFromStationName(station.name)
    }

    /**
     * Categorizes and ranks raw stations according to:
     * 1. European Country Whitelist
     * 2. Universal RailwayNameFormatter & Canonical Native Name Beautification
     * 3. Automatic 750m Geo-Deduplication (Haversine)
     * 4. Universal Token & Substring Search Matching
     * 5. City Categorization & Strict Single Top-Pinned Category Rule
     */
    fun process(
        rawStations: List<Station>,
        query: String,
        transitMode: TransitMode = TransitMode.TRAIN
    ): List<Station> {
        val normQ = normalizeDiacritics(query.trim())
        val cleanQ = normalizeDiacriticsAndPunctuation(query.trim())

        // 1. Strict European Country Whitelist (Interrail/DiscoverEU Scope)
        val europeanStations = rawStations.filter { isEuropeanCountry(it.countryCode) }
        if (europeanStations.isEmpty()) return emptyList()

        // 2. Canonical Name Beautification
        val beautifiedRaw = europeanStations.map { st ->
            val clean = StationNameBeautifier.beautify(st.name)
            if (clean != st.name) st.copy(name = clean) else st
        }

        // 3. Deduplicate initial raw stations by ID (preserving higher importance)
        val distinctById = beautifiedRaw
            .groupBy { it.id }
            .map { (_, duplicates) -> duplicates.maxByOrNull { it.importance } ?: duplicates.first() }

        // 4. Automatic 750m Geo-Deduplication (consolidates bilingual/punctuation variants)
        val geoDeduplicated = distinctById
            .groupBy { it.countryCode?.uppercase().orEmpty() }
            .flatMap { (_, countryStations) -> deduplicateGeoNearby(countryStations, 750.0) }

        // 5. Universal Search Matching: Keep valid matches
        val matchedStations = if (cleanQ.isNotBlank()) {
            geoDeduplicated.filter { station ->
                isMatch(station.name, station.cityName, station.alternativeNames, cleanQ)
            }
        } else {
            geoDeduplicated
        }

        if (matchedStations.isEmpty()) return emptyList()

        // Gather candidate city names from explicit cityName fields
        val allCityCandidates = matchedStations
            .mapNotNull { it.cityName?.trim()?.takeIf { c -> c.isNotBlank() } }
            .toSet()

        // 6. Group by normalized (cityName, countryCode) pair
        val clusters = matchedStations.groupBy { station ->
            val city = resolveGroupingCity(station, query, allCityCandidates)
            val country = station.countryCode?.uppercase().orEmpty()
            "${normalizeDiacritics(city)}_${country}"
        }

        data class StationCluster(
            val displayCityName: String,
            val countryCode: String?,
            val cityId: String?,
            val stations: List<Station>,
            val clusterScore: Double
        )

        // 7. Clean, score and sort each cluster
        val processedClusters = clusters.entries.map { (_, stationList) ->
            val groupingCity = resolveGroupingCity(stationList.first(), query, allCityCandidates)
            val displayCity = groupingCity.ifBlank {
                stationList.firstNotNullOfOrNull { it.cityName?.trim()?.takeIf { c -> c.isNotBlank() } }
                    ?: extractCityFromStationName(stationList.first().name)
            }
            val cCode = stationList.firstOrNull()?.countryCode?.uppercase()
            val normCity = normalizeDiacritics(displayCity)

            // A. Deduplicate by normalized station name within cluster (highest importance wins)
            val nameDeduplicated = stationList
                .groupBy { normalizeDiacritics(it.name) }
                .map { (_, duplicates) -> duplicates.maxByOrNull { it.importance } ?: duplicates.first() }

            val bareCityStation = nameDeduplicated.firstOrNull { normalizeDiacritics(it.name) == normCity }
            val clusterCityId = bareCityStation?.cityId ?: bareCityStation?.id ?: stationList.firstOrNull { !it.cityId.isNullOrBlank() }?.cityId

            // B. Strip bare city-name duplicates in multi-station hubs with specific named terminals
            val terminalKeywords = listOf(
                "gare", "station", "hbf", "hauptbahnhof", "centraal", "centrale",
                "central", "termini", "terminal", "airport", "aeroport", "flughafen",
                "atocha", "chamartin", "sants", "nord", "sud", "est", "ost", "west"
            )
            val hasSpecificNamedTerminals = nameDeduplicated.any { st ->
                val norm = normalizeDiacritics(st.name)
                norm != normCity && terminalKeywords.any { kw -> norm.contains(kw) }
            }

            val finalClusterStations = if (hasSpecificNamedTerminals) {
                // Remove bare city-name duplicates (e.g. "Paris", "PARIS") since "(All Stations)" represents it
                nameDeduplicated.filter { st -> normalizeDiacritics(st.name) != normCity }
            } else {
                nameDeduplicated
            }

            // Sort stations inside cluster by importance descending
            val sortedStations = finalClusterStations.sortedWith(
                compareByDescending<Station> { it.importance }
                    .thenByDescending { normalizeDiacritics(it.name) == normCity }
                    .thenBy { it.name.length }
            )

            // Cluster score: Maximum score of any station in this cluster
            val clusterScore = sortedStations.maxOfOrNull { st ->
                scoreStation(st.name, displayCity, st.importance, normQ, st.alternativeNames)
            } ?: 0.0

            StationCluster(
                displayCityName = displayCity,
                countryCode = cCode,
                cityId = clusterCityId,
                stations = sortedStations,
                clusterScore = clusterScore
            )
        }.sortedByDescending { it.clusterScore }

        // 8. Transform clusters into final categorized list enforcing "Single Top-Pinned Category"
        val result = mutableListOf<Station>()
        if (processedClusters.isEmpty()) return emptyList()

        val topCluster = processedClusters.first()
        val remainingClusters = processedClusters.drop(1)

        // Only the top cluster can produce an "(All Stations)" header if it has multiple stations
        if (topCluster.stations.size > 1) {
            val primaryStation = topCluster.stations.first()
            val headerId = if (transitMode == TransitMode.BUS) {
                topCluster.cityId ?: primaryStation.cityId ?: primaryStation.id
            } else {
                primaryStation.id
            }

            val headerStation = Station(
                id = headerId,
                name = "${topCluster.displayCityName} (All Stations)",
                cityName = topCluster.displayCityName,
                cityId = topCluster.cityId ?: primaryStation.cityId,
                countryCode = topCluster.countryCode,
                latitude = primaryStation.latitude,
                longitude = primaryStation.longitude,
                importance = primaryStation.importance,
                isCityGroupHeader = true,
                isChildStation = false,
                subtitleLocation = null,
                alternativeNames = CityAliasRegistry.getAliases(topCluster.displayCityName).toList()
            )
            result.add(headerStation)

            for (st in topCluster.stations) {
                result.add(
                    st.copy(
                        isCityGroupHeader = false,
                        isChildStation = true,
                        subtitleLocation = null
                    )
                )
            }
        } else {
            // Top cluster has only 1 station: emit as standalone item
            val single = topCluster.stations.first()
            val subtitle = if (!topCluster.displayCityName.isNullOrBlank() && !topCluster.countryCode.isNullOrBlank()) {
                "${topCluster.displayCityName}, ${topCluster.countryCode}"
            } else {
                topCluster.displayCityName ?: topCluster.countryCode
            }
            result.add(
                single.copy(
                    isCityGroupHeader = false,
                    isChildStation = false,
                    subtitleLocation = subtitle
                )
            )
        }

        // All remaining clusters (if any) are flattened into standalone items (strictly NO secondary "(All Stations)" headers!)
        val secondaryStations = remainingClusters.flatMap { it.stations }
            .sortedByDescending { st ->
                scoreStation(st.name, st.cityName, st.importance, normQ, st.alternativeNames)
            }

        for (st in secondaryStations) {
            val city = if (!st.cityName.isNullOrBlank()) st.cityName else extractCityFromStationName(st.name)
            val subtitle = if (!city.isNullOrBlank() && !st.countryCode.isNullOrBlank()) {
                "$city, ${st.countryCode}"
            } else {
                city ?: st.countryCode
            }
            result.add(
                st.copy(
                    isCityGroupHeader = false,
                    isChildStation = false,
                    subtitleLocation = subtitle
                )
            )
        }

        return result
    }
}
