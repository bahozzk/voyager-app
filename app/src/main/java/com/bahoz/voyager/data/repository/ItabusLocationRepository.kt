package com.bahoz.voyager.data.repository

import com.bahoz.voyager.data.remote.ItabusApiService
import com.bahoz.voyager.data.remote.dto.ItabusStationDto
import com.bahoz.voyager.domain.models.Station
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ItabusLocationRepository @Inject constructor(
    private val itabusApi: ItabusApiService
) {
    private val mutex = Mutex()
    private var cachedStations: List<ItabusStationDto>? = null
    private val stationMap = ConcurrentHashMap<String, ItabusStationDto>()

    suspend fun ensureLocationsLoaded(): List<ItabusStationDto> {
        cachedStations?.let { return it }

        return mutex.withLock {
            cachedStations?.let { return@withLock it }
            try {
                val response = itabusApi.getStations()
                val stations = response.data.orEmpty()
                cachedStations = stations

                stationMap.clear()
                stations.forEach { station ->
                    val code = station.code
                    if (!code.isNullOrBlank()) {
                        stationMap[code] = station
                    }
                }
                stations
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun normalizeText(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return withoutAccents.lowercase().trim()
    }

    private val englishItalianCityMap = mapOf(
        "rome" to "roma",
        "milan" to "milano",
        "florence" to "firenze",
        "venice" to "venezia",
        "naples" to "napoli",
        "turin" to "torino",
        "genoa" to "genova",
        "padua" to "padova"
    )

    suspend fun searchItabusCityIdLocally(query: String): String? {
        if (query.isBlank()) return null
        ensureLocationsLoaded()

        val trimmed = query.trim()
        // 1. Direct match on station/city code (e.g. ROM_T, MIL_T, NAP1, ROM1)
        if (stationMap.containsKey(trimmed)) {
            return stationMap[trimmed]?.code
        }
        stationMap.values.firstOrNull { it.code.equals(trimmed, ignoreCase = true) }?.let {
            return it.code
        }

        // 2. Normalize and strip parentheses and station keywords
        var clean = query.replace(Regex("\\(.*?\\)"), " ")
            .replace(Regex("(?i)\\bhl\\.n\\.\\b|\\bhbf\\b|\\bgare\\b|\\bzob\\b|\\buan\\b|\\bcentral\\b|\\bbus station\\b|\\btrain station\\b|\\bairport\\b|\\baeroport\\b|\\bterminal\\b|\\btiburtina\\b|\\blampugnano\\b|\\bmetropark\\b|\\blinate\\b|\\bmalpensa\\b|\\bfiumicino\\b"), " ")
            .trim()
        if (clean.contains(",")) {
            clean = clean.substringBefore(",").trim()
        }

        val normQuery = normalizeText(clean)
        if (normQuery.isBlank()) return null
        val itAlias = englishItalianCityMap[normQuery] ?: normQuery

        // Tier 1: City Root _T exact name match
        val t1 = stationMap.values.firstOrNull { s ->
            s.code?.endsWith("_T") == true && (normalizeText(s.name) == normQuery || normalizeText(s.name) == itAlias)
        }
        if (t1?.code != null) return t1.code

        // Tier 2: Any exact name match
        val t2 = stationMap.values.firstOrNull { s ->
            normalizeText(s.name) == normQuery || normalizeText(s.name) == itAlias
        }
        if (t2?.code != null) return t2.code

        // Tier 3: City Root _T prefix / contains match
        val t3 = stationMap.values.firstOrNull { s ->
            if (s.code?.endsWith("_T") != true) return@firstOrNull false
            val nNorm = normalizeText(s.name)
            nNorm.startsWith(normQuery) || nNorm.startsWith(itAlias) ||
                    normQuery.startsWith(nNorm) || itAlias.startsWith(nNorm) ||
                    nNorm.contains(normQuery) || nNorm.contains(itAlias)
        }
        if (t3?.code != null) return t3.code

        // Tier 4: Any prefix match on name
        val t4 = stationMap.values.firstOrNull { s ->
            val nNorm = normalizeText(s.name)
            nNorm.startsWith(normQuery) || nNorm.startsWith(itAlias)
        }
        if (t4?.code != null) return t4.code

        // Tier 5: City Root _T synonyms exact match
        val t5 = stationMap.values.firstOrNull { s ->
            s.code?.endsWith("_T") == true && s.synonyms?.any {
                val synNorm = normalizeText(it)
                synNorm == normQuery || synNorm == itAlias
            } == true
        }
        if (t5?.code != null) return t5.code

        // Tier 6: Any synonym match
        val t6 = stationMap.values.firstOrNull { s ->
            s.synonyms?.any {
                val synNorm = normalizeText(it)
                synNorm == normQuery || synNorm == itAlias || synNorm.contains(normQuery) || synNorm.contains(itAlias)
            } == true
        }
        if (t6?.code != null) return t6.code

        // Tier 7: Any substring match on name
        val t7 = stationMap.values.firstOrNull { s ->
            val nNorm = normalizeText(s.name)
            nNorm.contains(normQuery) || nNorm.contains(itAlias)
        }
        if (t7?.code != null) return t7.code

        return null
    }

    suspend fun searchStations(query: String): List<Station> {
        if (query.isBlank()) return emptyList()
        ensureLocationsLoaded()

        val normQuery = normalizeText(query)
        if (normQuery.isBlank()) return emptyList()
        val itAlias = englishItalianCityMap[normQuery] ?: normQuery

        val results = mutableListOf<Station>()
        val seenCodes = mutableSetOf<String>()

        stationMap.values.forEach { station ->
            val code = station.code.orEmpty()
            val nameNorm = normalizeText(station.name)
            val matchName = nameNorm.contains(normQuery) || nameNorm.contains(itAlias)
            val matchSyn = station.synonyms?.any {
                val synNorm = normalizeText(it)
                synNorm.contains(normQuery) || synNorm.contains(itAlias)
            } == true

            if ((matchName || matchSyn) && seenCodes.add(code)) {
                results.add(station.toDomain())
            }
        }

        // Prioritize city hubs (_T) and sort by importance
        return results.sortedWith(
            compareByDescending<Station> { it.id.endsWith("_T") }
                .thenByDescending { it.importance }
        ).take(12)
    }

    fun getStationByCode(code: String?): ItabusStationDto? {
        if (code == null) return null
        return stationMap[code]
    }
}
