package com.bahoz.voyager.data.repository

import android.content.Context
import com.bahoz.voyager.domain.models.Station
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.Normalizer
import java.util.Locale
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local European rail station search index built from trainline-eu/stations (ODbL).
 * Loaded lazily once on first train search from assets/trainline_stations.tsv.gz.
 */
@Singleton
class TrainlineStationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private data class TrainlineRecord(
        val id: String,
        val name: String,
        val parentId: String?,
        val parentName: String?,
        val country: String,
        val latitude: Double,
        val longitude: Double,
        val isMeta: Boolean,
        val hasUic: Boolean,
        val railOpCount: Int,
        val aliases: List<String>,
        val normName: String,
        val normAliases: List<String>
    )

    private val loadMutex = Mutex()

    @Volatile
    private var cachedRecords: List<TrainlineRecord>? = null

    suspend fun search(query: String, limit: Int = 20): List<Station> = withContext(Dispatchers.IO) {
        val normQuery = normalizeForSearch(query)
        if (normQuery.length < 2) return@withContext emptyList()

        val records = getRecords()
        val matches = ArrayList<Pair<Int, TrainlineRecord>>(32)

        for (i in records.indices) {
            val rec = records[i]
            val tier = matchTier(rec, normQuery)
            if (tier >= 0) {
                matches.add(tier to rec)
            }
        }

        matches.sortWith(
            compareBy<Pair<Int, TrainlineRecord>>(
                { it.first },
                { if (it.second.isMeta) 0 else 1 },
                { if (it.second.hasUic) 0 else 1 },
                { -it.second.railOpCount },
                { it.second.name.length },
                { it.second.normName }
            )
        )

        val out = ArrayList<Station>(minOf(limit, matches.size))
        for (i in 0 until minOf(limit, matches.size)) {
            out.add(matches[i].second.toStation())
        }
        out
    }

    private suspend fun getRecords(): List<TrainlineRecord> {
        cachedRecords?.let { return it }
        return loadMutex.withLock {
            cachedRecords?.let { return@withLock it }
            val parsed = loadFromAssets()
            cachedRecords = parsed
            parsed
        }
    }

    private fun loadFromAssets(): List<TrainlineRecord> {
        val list = ArrayList<TrainlineRecord>(46000)
        context.assets.open(ASSET_FILE).use { rawStream ->
            GZIPInputStream(rawStream).use { gzipStream ->
                BufferedReader(InputStreamReader(gzipStream, Charsets.UTF_8), 32 * 1024).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        if (line.isNotBlank()) {
                            val cols = line.split('\t')
                            if (cols.size >= 11) {
                                val lat = cols[5].toDoubleOrNull()
                                val lon = cols[6].toDoubleOrNull()
                                if (lat != null && lon != null) {
                                    val name = cols[1]
                                    val aliases = if (cols[10].isBlank()) {
                                        emptyList()
                                    } else {
                                        cols[10].split('|').filter { it.isNotBlank() }
                                    }
                                    val normAliases = if (aliases.isEmpty()) {
                                        emptyList()
                                    } else {
                                        aliases.map { normalizeForSearch(it) }
                                    }
                                    list.add(
                                        TrainlineRecord(
                                            id = cols[0],
                                            name = name,
                                            parentId = cols[2].ifBlank { null },
                                            parentName = cols[3].ifBlank { null },
                                            country = cols[4],
                                            latitude = lat,
                                            longitude = lon,
                                            isMeta = cols[7] == "1",
                                            hasUic = cols[8] == "1",
                                            railOpCount = cols[9].toIntOrNull() ?: 0,
                                            aliases = aliases,
                                            normName = normalizeForSearch(name),
                                            normAliases = normAliases
                                        )
                                    )
                                }
                            }
                        }
                        line = reader.readLine()
                    }
                }
            }
        }
        return list
    }

    private fun matchTier(rec: TrainlineRecord, normQuery: String): Int {
        if (rec.normName == normQuery) return 0
        for (i in rec.normAliases.indices) {
            if (rec.normAliases[i] == normQuery) return 0
        }
        if (rec.normName.startsWith(normQuery)) return 1
        for (i in rec.normAliases.indices) {
            if (rec.normAliases[i].startsWith(normQuery)) return 1
        }
        if (hasTokenPrefix(rec.normName, normQuery)) return 2
        for (i in rec.normAliases.indices) {
            if (hasTokenPrefix(rec.normAliases[i], normQuery)) return 2
        }
        if (normQuery.length >= 3) {
            if (rec.normName.contains(normQuery)) return 3
            for (i in rec.normAliases.indices) {
                if (rec.normAliases[i].contains(normQuery)) return 3
            }
        }
        return -1
    }

    private fun hasTokenPrefix(text: String, prefix: String): Boolean {
        var start = 0
        val len = text.length
        while (start < len) {
            if (text.startsWith(prefix, startIndex = start)) return true
            val nextSpace = text.indexOf(' ', startIndex = start)
            if (nextSpace == -1) break
            start = nextSpace + 1
        }
        return false
    }

    private fun TrainlineRecord.toStation(): Station {
        val isChild = !isMeta && parentId != null && !name.equals(parentName, ignoreCase = true)
        val subtitle = when {
            isChild && !parentName.isNullOrBlank() && country.isNotBlank() -> "$parentName, $country"
            country.isNotBlank() -> country
            !parentName.isNullOrBlank() -> parentName
            else -> null
        }
        val score = (if (isMeta) 10000.0 else 0.0) +
            (if (hasUic) 1000.0 else 0.0) +
            railOpCount * 100.0

        return Station(
            id = "trainline_$id",
            name = name,
            cityName = parentName ?: name,
            cityId = parentId?.let { "trainline_$it" } ?: if (isMeta) "trainline_$id" else null,
            countryCode = country.ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            importance = score,
            isCityGroupHeader = isMeta,
            isChildStation = isChild,
            subtitleLocation = subtitle,
            alternativeNames = aliases
        )
    }

    private fun normalizeForSearch(text: String): String {
        if (text.isBlank()) return ""
        val folded = text
            .replace("İ", "I").replace("ı", "i")
            .replace("ß", "ss")
            .replace("ø", "o").replace("Ø", "O")
            .replace("œ", "oe").replace("Œ", "OE")
            .replace("æ", "ae").replace("Æ", "AE")
            .replace("ł", "l").replace("Ł", "L")
        val nfd = Normalizer.normalize(folded, Normalizer.Form.NFD)
        val noMarks = COMBINING_MARKS_REGEX.replace(nfd, "")
        val lower = noMarks.lowercase(Locale.ROOT)
        return NON_ALNUM_REGEX.replace(lower, " ").trim()
    }

    companion object {
        private const val ASSET_FILE = "trainline_stations.tsv.gz"
        private val COMBINING_MARKS_REGEX = Regex("\\p{M}")
        private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    }
}
