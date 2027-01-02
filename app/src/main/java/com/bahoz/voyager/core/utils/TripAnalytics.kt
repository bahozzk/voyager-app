package com.bahoz.voyager.core.utils

import android.content.Context
import android.location.Geocoder
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.domain.models.chronologicalJourneys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.*

private val WALK_MODES = setOf("WALK", "FOOT", "BIKE", "BICYCLE", "CAR")
private val coordCountryCache = ConcurrentHashMap<String, String>()

private val CITY_TO_COUNTRY: Map<String, String> = mapOf(
    // FR
    "grenoble" to "FR", "paris" to "FR", "lyon" to "FR", "marseille" to "FR",
    "bordeaux" to "FR", "nice" to "FR", "strasbourg" to "FR", "lille" to "FR",
    "toulouse" to "FR", "nantes" to "FR", "montpellier" to "FR", "avignon" to "FR",
    "rennes" to "FR", "annecy" to "FR", "chambery" to "FR", "chamonix" to "FR",
    "dijon" to "FR", "reims" to "FR", "perpignan" to "FR", "valence" to "FR",
    "hendaye" to "FR", "biarritz" to "FR", "bayonne" to "FR", "mulhouse" to "FR",
    "metz" to "FR", "nancy" to "FR", "aix" to "FR", "cannes" to "FR",
    "tours" to "FR", "orleans" to "FR", "roanne" to "FR", "modane" to "FR",
    // ES / PT / AD
    "madrid" to "ES", "barcelona" to "ES", "barcelone" to "ES", "valencia" to "ES",
    "sevilla" to "ES", "seville" to "ES", "malaga" to "ES", "alicante" to "ES",
    "zaragoza" to "ES", "saragosse" to "ES", "bilbao" to "ES", "san sebastian" to "ES",
    "donostia" to "ES", "irun" to "ES", "figueres" to "ES", "girona" to "ES",
    "tarragona" to "ES", "cordoba" to "ES", "granada" to "ES", "murcia" to "ES",
    "salamanca" to "ES", "vigo" to "ES", "palma" to "ES", "leon" to "ES",
    "lisbon" to "PT", "lisboa" to "PT", "lisbonne" to "PT", "porto" to "PT",
    "faro" to "PT", "coimbra" to "PT", "braga" to "PT", "andorra" to "AD",
    // IT / VA / SM
    "roma" to "IT", "rome" to "IT", "milano" to "IT", "milan" to "IT",
    "firenze" to "IT", "florence" to "IT", "venezia" to "IT", "venice" to "IT",
    "venise" to "IT", "torino" to "IT", "turin" to "IT", "napoli" to "IT",
    "naples" to "IT", "bologna" to "IT", "bologne" to "IT", "genova" to "IT",
    "genoa" to "IT", "genes" to "IT", "verona" to "IT", "verone" to "IT",
    "padova" to "IT", "trieste" to "IT", "bari" to "IT", "palermo" to "IT",
    "pisa" to "IT", "pise" to "IT", "brescia" to "IT", "bergamo" to "IT",
    "bolzano" to "IT", "bozen" to "IT", "rimini" to "IT", "ancona" to "IT",
    "como" to "IT", "ventimiglia" to "IT", "catania" to "IT", "parma" to "IT",
    "modena" to "IT", "lecce" to "IT", "salerno" to "IT", "monaco" to "MC",
    "vatican" to "VA", "san marino" to "SM",
    // BE / NL / LU
    "bruxelles" to "BE", "brussels" to "BE", "brussel" to "BE", "antwerpen" to "BE",
    "antwerp" to "BE", "anvers" to "BE", "brugge" to "BE", "bruges" to "BE",
    "gent" to "BE", "ghent" to "BE", "gand" to "BE", "liege" to "BE",
    "luik" to "BE", "namur" to "BE", "leuven" to "BE", "charleroi" to "BE",
    "oostende" to "BE", "amsterdam" to "NL", "rotterdam" to "NL", "utrecht" to "NL",
    "eindhoven" to "NL", "den haag" to "NL", "hague" to "NL", "la haye" to "NL",
    "maastricht" to "NL", "groningen" to "NL", "arnhem" to "NL", "haarlem" to "NL",
    "leiden" to "NL", "delft" to "NL", "breda" to "NL", "tilburg" to "NL",
    "schiphol" to "NL", "zwolle" to "NL", "luxembourg" to "LU", "luxemburg" to "LU",
    // DE / AT / CH / LI
    "berlin" to "DE", "munchen" to "DE", "munich" to "DE", "hamburg" to "DE",
    "hambourg" to "DE", "frankfurt" to "DE", "francfort" to "DE", "koln" to "DE",
    "cologne" to "DE", "dusseldorf" to "DE", "stuttgart" to "DE", "leipzig" to "DE",
    "dresden" to "DE", "dresde" to "DE", "nurnberg" to "DE", "nuremberg" to "DE",
    "hannover" to "DE", "hanover" to "DE", "bremen" to "DE", "dortmund" to "DE",
    "essen" to "DE", "bonn" to "DE", "karlsruhe" to "DE", "mannheim" to "DE",
    "freiburg" to "DE", "augsburg" to "DE", "heidelberg" to "DE", "mainz" to "DE",
    "passau" to "DE", "rostock" to "DE", "lubeck" to "DE", "kiel" to "DE",
    "aachen" to "DE", "offenburg" to "DE", "ulm" to "DE", "flensburg" to "DE",
    "wien" to "AT", "vienna" to "AT", "vienne" to "AT", "salzburg" to "AT",
    "salzbourg" to "AT", "innsbruck" to "AT", "graz" to "AT", "linz" to "AT",
    "klagenfurt" to "AT", "villach" to "AT", "bregenz" to "AT", "hallstatt" to "AT",
    "zurich" to "CH", "geneve" to "CH", "geneva" to "CH", "genf" to "CH",
    "basel" to "CH", "bale" to "CH", "bern" to "CH", "berne" to "CH",
    "lausanne" to "CH", "luzern" to "CH", "lucerne" to "CH", "lugano" to "CH",
    "interlaken" to "CH", "zermatt" to "CH", "brig" to "CH", "chur" to "CH",
    "montreux" to "CH", "vaduz" to "LI",
    // NORDICS
    "stockholm" to "SE", "goteborg" to "SE", "gothenburg" to "SE", "malmo" to "SE",
    "uppsala" to "SE", "lund" to "SE", "helsingborg" to "SE", "linkoping" to "SE",
    "norrkoping" to "SE", "orebro" to "SE", "kiruna" to "SE", "abisko" to "SE",
    "kobenhavn" to "DK", "copenhagen" to "DK", "copenhague" to "DK", "aarhus" to "DK",
    "odense" to "DK", "aalborg" to "DK", "padborg" to "DK", "kolding" to "DK",
    "roskilde" to "DK", "oslo" to "NO", "bergen" to "NO", "trondheim" to "NO",
    "stavanger" to "NO", "narvik" to "NO", "flam" to "NO", "tromso" to "NO",
    "helsinki" to "FI", "turku" to "FI", "tampere" to "FI", "rovaniemi" to "FI",
    // CENTRAL / EASTERN / BALKANS / UK / TR
    "praha" to "CZ", "prague" to "CZ", "brno" to "CZ", "ostrava" to "CZ",
    "plzen" to "CZ", "olomouc" to "CZ", "cesky krumlov" to "CZ", "breclav" to "CZ",
    "bratislava" to "SK", "kosice" to "SK", "zilina" to "SK", "poprad" to "SK",
    "krakow" to "PL", "krakov" to "PL", "cracovie" to "PL", "warszawa" to "PL",
    "warsaw" to "PL", "varsovie" to "PL", "gdansk" to "PL", "wroclaw" to "PL",
    "poznan" to "PL", "katowice" to "PL", "lodz" to "PL", "szczecin" to "PL",
    "lublin" to "PL", "zakopane" to "PL", "budapest" to "HU", "gyor" to "HU",
    "debrecen" to "HU", "szeged" to "HU", "pecs" to "HU", "bucuresti" to "RO",
    "bucharest" to "RO", "brasov" to "RO", "cluj" to "RO", "timisoara" to "RO",
    "sofia" to "BG", "plovdiv" to "BG", "varna" to "BG", "burgas" to "BG",
    "zagreb" to "HR", "split" to "HR", "rijeka" to "HR", "dubrovnik" to "HR",
    "ljubljana" to "SI", "maribor" to "SI", "bled" to "SI", "koper" to "SI",
    "beograd" to "RS", "belgrade" to "RS", "novi sad" to "RS", "nis" to "RS",
    "sarajevo" to "BA", "mostar" to "BA", "podgorica" to "ME", "bar" to "ME",
    "skopje" to "MK", "tirana" to "AL", "athens" to "GR", "athina" to "GR",
    "thessaloniki" to "GR", "istanbul" to "TR", "ankara" to "TR", "edirne" to "TR",
    "halkali" to "TR", "izmir" to "TR", "london" to "GB", "londres" to "GB",
    "edinburgh" to "GB", "edimbourg" to "GB", "manchester" to "GB", "birmingham" to "GB",
    "glasgow" to "GB", "liverpool" to "GB", "oxford" to "GB", "cambridge" to "GB",
    "york" to "GB", "bath" to "GB", "bristol" to "GB", "cardiff" to "GB",
    "belfast" to "GB", "dublin" to "IE", "cork" to "IE", "galway" to "IE",
    "tallinn" to "EE", "riga" to "LV", "vilnius" to "LT", "kaunas" to "LT",
    "kyiv" to "UA", "lviv" to "UA", "odesa" to "UA"
)

private val SORTED_CITY_KEYS = CITY_TO_COUNTRY.keys.sortedByDescending { it.length }

fun normGeoText(raw: String): String {
    val t = raw.replace("İ", "I").replace("ı", "i")
        .replace("ø", "o").replace("Ø", "O")
        .replace("ł", "l").replace("Ł", "L")
        .replace("ß", "ss")
    return Normalizer.normalize(t, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .replace(Regex("[^a-zA-Z0-9]+"), " ")
        .trim().lowercase(Locale.ROOT)
}

fun flagEmoji(iso2: String): String {
    val c = iso2.trim().uppercase(Locale.ROOT)
    if (c.length != 2 || !c.all { it in 'A'..'Z' }) return ""
    return String(intArrayOf(0x1F1E6 + (c[0] - 'A'), 0x1F1E6 + (c[1] - 'A')), 0, 2)
}

fun resolveCountryIsoOffline(rawName: String): String? {
    val paren = Regex("\\(([A-Z]{2})\\)").find(rawName)?.groupValues?.get(1)
    if (paren != null && paren in CountryCodeHelper.INTERRAIL_COUNTRIES) return paren
    val cleaned = normGeoText(StationNameCleaner.cleanCityName(rawName))
    CITY_TO_COUNTRY[cleaned]?.let { return it }
    val fullNorm = normGeoText(rawName)
    CITY_TO_COUNTRY[fullNorm]?.let { return it }
    for (k in SORTED_CITY_KEYS) {
        if (cleaned == k || " $fullNorm ".contains(" $k ")) return CITY_TO_COUNTRY[k]
    }
    return null
}

suspend fun resolveCountryIsoAsync(
    context: Context,
    rawName: String,
    lat: Double = 0.0,
    lon: Double = 0.0
): String? {
    resolveCountryIsoOffline(rawName)?.let { return it }
    if (lat == 0.0 && lon == 0.0) return null
    val key = "%.2f,%.2f".format(Locale.US, lat, lon)
    coordCountryCache[key]?.let { return it.ifBlank { null } }
    return withContext(Dispatchers.IO) {
        val code = runCatching {
            @Suppress("DEPRECATION")
            val addr = Geocoder(context, Locale.ROOT).getFromLocation(lat, lon, 1)?.firstOrNull()
            CountryCodeHelper.normalize(addr?.countryCode)
        }.getOrNull()
        coordCountryCache[key] = code.orEmpty()
        code
    }
}

fun splitCityAndStation(raw: String?): Pair<String, String?> {
    val formatted = StationNameFormatter.format(raw).replace(Regex("\\s*\\([A-Z]{2}\\)\\s*$"), "").trim()
    val city = StationNameCleaner.cleanCityName(raw.orEmpty()).ifBlank { formatted }
    if (formatted.isBlank() || formatted.equals(city, ignoreCase = true)) return city to null
    val nCity = normGeoText(city)
    val nFull = normGeoText(formatted)
    if (nCity.isBlank() || nCity == nFull) return city to null
    val stripped = if (formatted.lowercase(Locale.ROOT).startsWith(city.lowercase(Locale.ROOT))) {
        formatted.substring(city.length).trim().trimStart('-', ',', '/', '•', ' ').trim()
    } else {
        formatted
    }
    val sub = stripped.takeIf { it.isNotBlank() && !it.equals(city, ignoreCase = true) }
    return city to sub
}

fun extractOperatorBrands(journey: Journey): List<RailOperatorBrand> =
    journey.legs
        .filter { it.mode.uppercase(Locale.ROOT) !in WALK_MODES }
        .mapNotNull { leg -> RailOperatorResolver.resolve(leg.agencyName, leg.lineName ?: leg.tripShortName ?: leg.headsign) }
        .distinctBy { it.id }

fun extractOperatorBrand(leg: Leg): RailOperatorBrand? =
    if (leg.mode.uppercase(Locale.ROOT) in WALK_MODES) null
    else RailOperatorResolver.resolve(leg.agencyName, leg.lineName ?: leg.tripShortName ?: leg.headsign)

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 12742.0 * atan2(sqrt(a.coerceAtLeast(0.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
}

fun isValidCoord(lat: Double, lon: Double): Boolean =
    (lat != 0.0 || lon != 0.0) && lat in -90.0..90.0 && lon in -180.0..180.0

fun legDistanceKm(leg: Leg): Double {
    val decoded = leg.points?.takeIf { it.isNotBlank() }?.let {
        runCatching { PolylineDecoder.decode(it, leg.polylinePrecision) }.getOrNull()
    }.orEmpty()
    if (decoded.size >= 2) {
        var sum = 0.0
        for (i in 0 until decoded.lastIndex) {
            val a = decoded[i]; val b = decoded[i + 1]
            if (isValidCoord(a.latitude, a.longitude) && isValidCoord(b.latitude, b.longitude)) {
                sum += haversineKm(a.latitude, a.longitude, b.latitude, b.longitude)
            }
        }
        return sum
    }
    return if (isValidCoord(leg.fromLat, leg.fromLon) && isValidCoord(leg.toLat, leg.toLon)) {
        haversineKm(leg.fromLat, leg.fromLon, leg.toLat, leg.toLon)
    } else 0.0
}

fun tripDistanceKm(trip: Trip): Int =
    trip.journeys.sumOf { j -> j.legs.sumOf { legDistanceKm(it) } }.roundToInt()

fun formatDistanceKm(km: Int): String =
    if (km >= 1000) "%,d km".format(Locale.getDefault(), km) else "$km km"

fun isSameStopCity(lat1: Double, lon1: Double, name1: String, lat2: Double, lon2: Double, name2: String): Boolean {
    if (isValidCoord(lat1, lon1) && isValidCoord(lat2, lon2) && haversineKm(lat1, lon1, lat2, lon2) <= 35.0) return true
    val a = normGeoText(StationNameCleaner.cleanCityName(name1))
    val b = normGeoText(StationNameCleaner.cleanCityName(name2))
    return a.isNotEmpty() && b.isNotEmpty() && (a == b || (minOf(a.length, b.length) >= 4 && (a.startsWith("$b ") || b.startsWith("$a "))))
}

fun Trip.uniqueSlideCities(): List<Pair<String, String>> {
    val ordered = chronologicalJourneys()
    val seen = HashSet<String>()
    val result = mutableListOf<Pair<String, String>>()
    fun push(raw: String) {
        val label = StationNameCleaner.cleanCityName(raw)
        if (label.isBlank() || label.equals("Europe", ignoreCase = true)) return
        val key = CityImageProvider.resolveBestCityKey(raw, name, emoji)
        val norm = normGeoText(key.ifBlank { label })
        if (norm.isNotEmpty() && seen.add(norm)) result.add(key to label)
    }
    ordered.forEach { j -> push(j.departureCity); push(j.arrivalCity) }
    return result
}
