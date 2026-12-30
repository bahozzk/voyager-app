package com.bahoz.voyager.data.repository

import android.content.Context
import android.util.Log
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
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local European rail station search index built from trainline-eu/stations (ODbL).
 * Loaded lazily once on first train search from plain assets/trainline_stations.tsv
 * (compressed inside the APK zip automatically by Android packaging).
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
        val isRootMeta: Boolean,
        val hasUic: Boolean,
        val isAirport: Boolean,
        val railOpCount: Int,
        val aliases: List<String>,
        val normName: String,
        val normAliases: List<String>
    )

    private class StationIndex(
        val records: List<TrainlineRecord>,
        val childrenByRootId: Map<String, List<TrainlineRecord>>,
        val rootIds: Set<String>
    )

    private val loadMutex = Mutex()

    @Volatile
    private var cachedIndex: StationIndex? = null

    suspend fun search(query: String, limit: Int = 20): List<Station> = withContext(Dispatchers.IO) {
        val normQuery = normalizeForSearch(query)
        if (normQuery.length < 2) return@withContext emptyList()

        val index = try {
            getIndex()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $ASSET_FILE", e)
            return@withContext listOf(
                Station(
                    id = "trainline_err",
                    name = "Arama hatası: ${e.javaClass.simpleName}",
                    subtitleLocation = e.message?.take(80),
                    latitude = 0.0,
                    longitude = 0.0
                )
            )
        }

        val records = index.records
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
                { if (it.second.isRootMeta) 0 else 1 },
                { if (it.second.hasUic) 0 else 1 },
                { -it.second.railOpCount },
                { it.second.name.length },
                { it.second.normName }
            )
        )

        val out = ArrayList<Station>(minOf(limit, matches.size + 8))
        val usedIds = HashSet<String>(minOf(limit, matches.size + 8))

        val topRecord = matches.firstOrNull()?.second
        if (topRecord != null && topRecord.isRootMeta) {
            out.add(topRecord.toStation(isHeader = true, isChild = false))
            usedIds.add(topRecord.id)

            val children = index.childrenByRootId[topRecord.id].orEmpty()
            val maxChildren = minOf(MAX_GROUPED_CHILDREN, children.size)
            for (i in 0 until maxChildren) {
                if (out.size >= limit) break
                val child = children[i]
                if (usedIds.add(child.id)) {
                    out.add(child.toStation(isHeader = false, isChild = true))
                }
            }
        }

        for (i in matches.indices) {
            if (out.size >= limit) break
            val rec = matches[i].second
            if (usedIds.add(rec.id)) {
                out.add(rec.toStation(isHeader = false, isChild = false))
            }
        }
        out
    }

    suspend fun isRootMetaStation(stationId: String): Boolean = withContext(Dispatchers.IO) {
        if (!stationId.startsWith("trainline_")) return@withContext false
        val rawId = stationId.removePrefix("trainline_")
        val index = runCatching { getIndex() }.getOrNull() ?: return@withContext false
        index.rootIds.contains(rawId)
    }

    private suspend fun getIndex(): StationIndex {
        cachedIndex?.let { return it }
        return loadMutex.withLock {
            cachedIndex?.let { return@withLock it }
            val loaded = loadFromAssets()
            if (loaded.records.isEmpty()) {
                throw IllegalStateException("Asset $ASSET_FILE parsed 0 stations")
            }
            cachedIndex = loaded
            loaded
        }
    }

    private fun loadFromAssets(): StationIndex {
        val list = ArrayList<TrainlineRecord>(46000)
        val rootIds = HashSet<String>(700)

        context.assets.open(ASSET_FILE).use { rawStream ->
            BufferedReader(InputStreamReader(rawStream, Charsets.UTF_8), 64 * 1024).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotEmpty()) {
                        val cols = line.split('\t')
                        if (cols.size >= 12) {
                            val lat = cols[5].toDoubleOrNull()
                            val lon = cols[6].toDoubleOrNull()
                            if (lat != null && lon != null) {
                                val id = cols[0]
                                val name = cols[1]
                                val isRootMeta = cols[7] == "1"
                                val aliasCol = cols[11]
                                val aliases = if (aliasCol.isEmpty()) {
                                    emptyList()
                                } else {
                                    aliasCol.split('|').filter { it.isNotEmpty() }
                                }
                                val normAliases = if (aliases.isEmpty()) {
                                    emptyList()
                                } else {
                                    aliases.map { normalizeForSearch(it) }
                                }
                                if (isRootMeta) rootIds.add(id)
                                list.add(
                                    TrainlineRecord(
                                        id = id,
                                        name = name,
                                        parentId = cols[2].ifEmpty { null },
                                        parentName = cols[3].ifEmpty { null },
                                        country = cols[4],
                                        latitude = lat,
                                        longitude = lon,
                                        isRootMeta = isRootMeta,
                                        hasUic = cols[8] == "1",
                                        isAirport = cols[10] == "1",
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

        val childrenMap = HashMap<String, MutableList<TrainlineRecord>>(rootIds.size)
        for (i in list.indices) {
            val rec = list[i]
            val pid = rec.parentId
            if (pid != null && pid in rootIds) {
                childrenMap.getOrPut(pid) { ArrayList(8) }.add(rec)
            }
        }

        val childComparator = compareBy<TrainlineRecord>(
            { if (it.hasUic) 0 else 1 },
            { -it.railOpCount },
            { it.name.length },
            { it.normName }
        )
        for (kids in childrenMap.values) {
            kids.sortWith(childComparator)
        }

        Log.d(TAG, "Loaded ${list.size} Trainline stations (${rootIds.size} root cities)")
        return StationIndex(records = list, childrenByRootId = childrenMap, rootIds = rootIds)
    }

    private fun matchTier(rec: TrainlineRecord, normQuery: String): Int {
        if (rec.normName == normQuery) {
            return if (rec.isRootMeta) 0 else 2
        }
        for (i in rec.normAliases.indices) {
            if (rec.normAliases[i] == normQuery) {
                return if (rec.isRootMeta) 1 else 4
            }
        }
        if (rec.normName.startsWith(normQuery)) return 3
        for (i in rec.normAliases.indices) {
            if (rec.normAliases[i].startsWith(normQuery)) return 5
        }
        if (hasTokenPrefix(rec.normName, normQuery)) return 5
        for (i in rec.normAliases.indices) {
            if (hasTokenPrefix(rec.normAliases[i], normQuery)) return 6
        }
        if (normQuery.length >= 3) {
            if (rec.normName.contains(normQuery)) return 6
            for (i in rec.normAliases.indices) {
                if (rec.normAliases[i].contains(normQuery)) return 6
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

    private fun TrainlineRecord.toStation(isHeader: Boolean, isChild: Boolean): Station {
        val subtitle = when {
            isHeader -> country.ifEmpty { null }
            isChild -> null
            !parentName.isNullOrBlank() && !parentName.equals(name, ignoreCase = true) && country.isNotEmpty() -> "$parentName, $country"
            country.isNotEmpty() -> country
            !parentName.isNullOrBlank() -> parentName
            else -> null
        }
        val score = (if (isRootMeta) 10000.0 else 0.0) +
            (if (hasUic) 1000.0 else 0.0) +
            railOpCount * 100.0

        return Station(
            id = "trainline_$id",
            name = name,
            cityName = parentName ?: name,
            cityId = parentId?.let { "trainline_$it" } ?: if (isRootMeta) "trainline_$id" else null,
            countryCode = country.ifEmpty { null },
            latitude = latitude,
            longitude = longitude,
            importance = score,
            isCityGroupHeader = isHeader,
            isChildStation = isChild,
            subtitleLocation = subtitle,
            alternativeNames = aliases,
            isAirport = isAirport
        )
    }

    private fun normalizeForSearch(text: String): String {
        if (text.isEmpty()) return ""
        val folded = text
            .replace("İ", "I").replace("ı", "i")
            .replace("ß", "ss")
            .replace("ø", "o").replace("Ø", "O")
            .replace("œ", "oe").replace("Œ", "OE")
            .replace("æ", "ae").replace("Æ", "AE")
            .replace("ł", "l").replace("Ł", "L")
        val nfd = Normalizer.normalize(folded, Normalizer.Form.NFD)
        val out = StringBuilder(nfd.length)
        var lastWasSpace = true
        for (i in 0 until nfd.length) {
            val ch = nfd[i]
            val type = Character.getType(ch)
            if (
                type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            val lc = ch.lowercaseChar()
            if ((lc in 'a'..'z') || (lc in '0'..'9')) {
                out.append(lc)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                out.append(' ')
                lastWasSpace = true
            }
        }
        val len = out.length
        if (len > 0 && out[len - 1] == ' ') {
            out.setLength(len - 1)
        }
        return out.toString()
    }

    companion object {
        private const val TAG = "VoyagerGeocode"
        private const val ASSET_FILE = "trainline_stations.tsv"
        private const val MAX_GROUPED_CHILDREN = 8
    }
}
