package com.bahoz.voyager.data.repository

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.StationNameCleaner
import com.bahoz.voyager.data.remote.RegioJetApiService
import com.bahoz.voyager.data.remote.dto.RegioJetCityDto
import com.bahoz.voyager.data.remote.dto.RegioJetCountryDto
import com.bahoz.voyager.data.remote.dto.RegioJetStationDto
import com.bahoz.voyager.domain.models.Station
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RegioJetLocationRepository @Inject constructor(
    private val regioJetApi: RegioJetApiService
) {
    private val mutex = Mutex()
    private var cachedLocations: List<RegioJetCountryDto>? = null

    private val stationMap = ConcurrentHashMap<Long, RegioJetStationDto>()
    private val cityMap = ConcurrentHashMap<Long, RegioJetCityDto>()
    private val cityCountryCodeMap = ConcurrentHashMap<Long, String>()

    suspend fun ensureLocationsLoaded(): List<RegioJetCountryDto> {
        cachedLocations?.let { return it }

        return mutex.withLock {
            cachedLocations?.let { return@withLock it }
            try {
                val locations = regioJetApi.getLocations()
                cachedLocations = locations

                stationMap.clear()
                cityMap.clear()
                cityCountryCodeMap.clear()

                locations.forEach { country ->
                    val countryCode = country.code ?: country.country.orEmpty()
                    country.cities?.forEach { city ->
                        city.id?.let { cId ->
                            cityMap[cId] = city
                            cityCountryCodeMap[cId] = countryCode
                        }
                        city.stations?.forEach { station ->
                            station.id?.let { sId ->
                                stationMap[sId] = station
                            }
                        }
                    }
                }
                locations
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun normalizeText(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val t = text.replace("İ", "I").replace("ı", "i")
        val withoutAccents = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return withoutAccents.lowercase().trim()
    }

    suspend fun searchCityIdLocally(query: String): Long? {
        if (query.isBlank()) return null
        ensureLocationsLoaded()

        val trimmed = query.trim()

        // 1. Direct numeric ID (station ID or city ID)
        trimmed.toLongOrNull()?.let { idCandidate ->
            if (cityMap.containsKey(idCandidate)) return idCandidate
            val st = stationMap[idCandidate]
            if (st != null) {
                val parent = cityMap.values.firstOrNull { city -> city.stations?.any { it.id == idCandidate } == true }
                if (parent?.id != null) return parent.id
            }
        }

        val cleanCity = StationNameCleaner.cleanCityName(trimmed)
        val normClean = normalizeText(cleanCity)
        val normRaw = normalizeText(trimmed)
        if (normClean.isBlank() && normRaw.isBlank()) return null

        // 2. Exact match on city name or aliases
        val exactCity = cityMap.values.firstOrNull { city ->
            val cNorm = normalizeText(city.name)
            val nameMatch = (normClean.isNotBlank() && cNorm == normClean) || (normRaw.isNotBlank() && cNorm == normRaw)
            val aliasMatch = city.aliases?.any { a ->
                val aNorm = normalizeText(a)
                (normClean.isNotBlank() && aNorm == normClean) || (normRaw.isNotBlank() && aNorm == normRaw)
            } == true
            nameMatch || aliasMatch
        }
        if (exactCity?.id != null) return exactCity.id

        // 2b. Check external CityAliasRegistry aliases against RegioJet city name or aliases
        val candidateNames = listOfNotNull(cleanCity.takeIf { it.isNotBlank() }, trimmed.takeIf { it.isNotBlank() })
        for (candidate in candidateNames) {
            val registryAliases = CityAliasRegistry.getAliases(candidate).map { normalizeText(it) }
            if (registryAliases.isNotEmpty()) {
                val matchedByAlias = cityMap.values.firstOrNull { city ->
                    val cNorm = normalizeText(city.name)
                    registryAliases.contains(cNorm) || city.aliases?.any { a -> registryAliases.contains(normalizeText(a)) } == true
                }
                if (matchedByAlias?.id != null) return matchedByAlias.id
            }
        }

        // 3. Word-boundary token match for compound city names or aliases (min length 3)
        // e.g. "Amsterdam Centraal" -> "Amsterdam", "Frankfurt(Main)Hbf" -> "Frankfurt am Main", "Köln Hbf" -> "Cologne/Bonn Airport"
        val wordBoundaryCity = cityMap.values.firstOrNull { city ->
            val cNorm = normalizeText(city.name)
            val cityMatches = if (cNorm.length >= 3) {
                val pattern = Regex("\\b${Regex.escape(cNorm)}\\b", RegexOption.IGNORE_CASE)
                pattern.containsMatchIn(normClean) || pattern.containsMatchIn(normRaw) ||
                        (normClean.length >= 3 && Regex("\\b${Regex.escape(normClean)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(cNorm))
            } else false

            val aliasMatches = city.aliases?.any { a ->
                val aNorm = normalizeText(a)
                if (aNorm.length >= 3) {
                    val pattern = Regex("\\b${Regex.escape(aNorm)}\\b", RegexOption.IGNORE_CASE)
                    pattern.containsMatchIn(normClean) || pattern.containsMatchIn(normRaw) ||
                            (normClean.length >= 3 && Regex("\\b${Regex.escape(normClean)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(aNorm))
                } else false
            } == true

            cityMatches || aliasMatches
        }
        if (wordBoundaryCity?.id != null) return wordBoundaryCity.id

        // 4. Exact match on station fullname (min length 6)
        val stationMatch = stationMap.values.firstOrNull { st ->
            val fullNorm = normalizeText(st.fullname)
            if (fullNorm.length >= 6) {
                fullNorm == normRaw || fullNorm == normClean ||
                        (normClean.length >= 5 && fullNorm.startsWith(normClean))
            } else false
        }
        if (stationMatch?.id != null) {
            val parentCity = cityMap.values.firstOrNull { city ->
                city.stations?.any { it.id == stationMatch.id } == true
            }
            if (parentCity?.id != null) return parentCity.id
        }

        return null
    }

    suspend fun searchStations(query: String): List<Station> {
        if (query.isBlank()) return emptyList()
        ensureLocationsLoaded()

        val cleanQuery = query.replace(Regex("\\(.*?\\)"), "").trim().lowercase()
        if (cleanQuery.isBlank()) return emptyList()

        val results = mutableListOf<Station>()
        val seenStationIds = mutableSetOf<String>()

        cityMap.values.forEach { city ->
            val cityName = city.name.orEmpty()
            val countryCode = cityCountryCodeMap[city.id]
            val cityMatches = cityName.lowercase().contains(cleanQuery) ||
                    city.aliases?.any { it.lowercase().contains(cleanQuery) } == true

            city.stations?.forEach { station ->
                val stationIdStr = station.id?.toString().orEmpty()
                val stationMatches = station.name?.lowercase()?.contains(cleanQuery) == true ||
                        station.fullname?.lowercase()?.contains(cleanQuery) == true

                if ((cityMatches || stationMatches) && seenStationIds.add(stationIdStr)) {
                    results.add(station.toDomain(cityName = cityName, countryCode = countryCode))
                }
            }
        }

        return results.take(10)
    }

    fun getStationById(stationId: Long?): RegioJetStationDto? {
        if (stationId == null) return null
        return stationMap[stationId]
    }

    fun getCityById(cityId: Long?): RegioJetCityDto? {
        if (cityId == null) return null
        return cityMap[cityId]
    }

    fun getCityNameForStation(stationId: Long?): String? {
        if (stationId == null) return null
        return cityMap.values.firstOrNull { city ->
            city.stations?.any { it.id == stationId } == true
        }?.name
    }
}
