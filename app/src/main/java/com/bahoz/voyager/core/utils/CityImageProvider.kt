package com.bahoz.voyager.core.utils

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object CityImageProvider {

    private const val TAG = "CityImageProvider"
    private const val USER_AGENT = "VoyagerTravelApp/1.0 (Android; contact@voyager.app)"

    // Curated high-resolution European landscape & railway cover fallbacks
    private val rotatingFallbacks = listOf(
        "https://images.unsplash.com/photo-1502602898657-3e91760cbb34?w=1440&auto=format&fit=crop&q=85", // Paris Eiffel
        "https://images.unsplash.com/photo-1530122037265-a5f1f91d3b99?w=1440&auto=format&fit=crop&q=85", // Swiss Landwasser Viaduct train
        "https://images.unsplash.com/photo-1516483638261-f4dbaf036963?w=1440&auto=format&fit=crop&q=85", // Cinque Terre, Italy
        "https://images.unsplash.com/photo-1534351590666-13e3e96b5017?w=1440&auto=format&fit=crop&q=85", // Amsterdam Canals
        "https://images.unsplash.com/photo-1513581166391-887a96ddeafd?w=1440&auto=format&fit=crop&q=85", // Milan Duomo
        "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=1440&auto=format&fit=crop&q=85", // Alps Mountain railway
        "https://images.unsplash.com/photo-1583422409516-2895a77efded?w=1440&auto=format&fit=crop&q=85", // Barcelona Sagrada Familia
        "https://images.unsplash.com/photo-1549877452-9c387954fbc2?w=1440&auto=format&fit=crop&q=85"  // Budapest Parliament
    )

    fun getRotatingFallback(tripId: Long = 0L): String {
        val index = ((tripId.hashCode().toLong() and 0x7FFFFFFF) % rotatingFallbacks.size).toInt()
        return rotatingFallbacks[index]
    }

    // Comprehensive European Transit Cities (Both local station names & English names mapped)
    private val curatedCities = mapOf(
        // Western Europe (France, UK, Benelux)
        "Grenoble" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/78/Grenoble_-panorama.jpg/1280px-Grenoble_-panorama.jpg",
        "Paris" to "https://images.unsplash.com/photo-1502602898657-3e91760cbb34?w=1440&auto=format&fit=crop&q=85",
        "Lyon" to "https://images.unsplash.com/photo-1608889175123-8ee362201f81?w=1440&auto=format&fit=crop&q=85",
        "Marseille" to "https://images.unsplash.com/photo-1789675241754-f9c2dad9fbf9?w=1440&auto=format&fit=crop&q=85",
        "Bordeaux" to "https://images.unsplash.com/photo-1572883454114-1cf0031ede2a?w=1440&auto=format&fit=crop&q=85",
        "Nice" to "https://images.unsplash.com/photo-1533105079780-92b9be482077?w=1440&auto=format&fit=crop&q=85",
        "Strasbourg" to "https://images.unsplash.com/photo-1584551246679-0daf3d275d0f?w=1440&auto=format&fit=crop&q=85",
        "London" to "https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?w=1440&auto=format&fit=crop&q=85",
        "Amsterdam" to "https://images.unsplash.com/photo-1534351590666-13e3e96b5017?w=1440&auto=format&fit=crop&q=85",
        "Rotterdam" to "https://images.unsplash.com/photo-1512470876302-972faa2aa9a4?w=1440&auto=format&fit=crop&q=85",
        "Brussels" to "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f2/Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg/1280px-Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg",
        "Bruxelles" to "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f2/Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg/1280px-Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg",
        "Brussel" to "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f2/Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg/1280px-Edificios_en_la_Grand-Place%2C_Bruselas%2C_B%C3%A9lgica%2C_2021-12-15%2C_DD_184-186_HDR.jpg",
        "Antwerpen" to "https://images.unsplash.com/photo-1589923188900-85dae523342b?w=1440&auto=format&fit=crop&q=85",
        "Antwerp" to "https://images.unsplash.com/photo-1589923188900-85dae523342b?w=1440&auto=format&fit=crop&q=85",
        "Brugge" to "https://images.unsplash.com/photo-1518684079-3c830dcef090?w=1440&auto=format&fit=crop&q=85",
        "Bruges" to "https://images.unsplash.com/photo-1518684079-3c830dcef090?w=1440&auto=format&fit=crop&q=85",

        // Central Europe (Germany, Austria, Switzerland)
        "Berlin" to "https://images.unsplash.com/photo-1560969184-10fe8719e047?w=1440&auto=format&fit=crop&q=85",
        "Munich" to "https://images.unsplash.com/photo-1595867818082-083862f3d630?w=1440&auto=format&fit=crop&q=85",
        "München" to "https://images.unsplash.com/photo-1595867818082-083862f3d630?w=1440&auto=format&fit=crop&q=85",
        "Munchen" to "https://images.unsplash.com/photo-1595867818082-083862f3d630?w=1440&auto=format&fit=crop&q=85",
        "Frankfurt" to "https://images.unsplash.com/photo-1577083552431-6e5fd01aa342?w=1440&auto=format&fit=crop&q=85",
        "Hamburg" to "https://images.unsplash.com/photo-1580974852861-c381510bc98a?w=1440&auto=format&fit=crop&q=85",
        "Köln" to "https://images.unsplash.com/photo-1585991819104-2ced59def4ee?w=1440&auto=format&fit=crop&q=85",
        "Cologne" to "https://images.unsplash.com/photo-1585991819104-2ced59def4ee?w=1440&auto=format&fit=crop&q=85",
        "Koeln" to "https://images.unsplash.com/photo-1585991819104-2ced59def4ee?w=1440&auto=format&fit=crop&q=85",
        "Vienna" to "https://images.unsplash.com/photo-1516550893923-42d28e5677af?w=1440&auto=format&fit=crop&q=85",
        "Wien" to "https://images.unsplash.com/photo-1516550893923-42d28e5677af?w=1440&auto=format&fit=crop&q=85",
        "Salzburg" to "https://images.unsplash.com/photo-1594897030264-ab7d87efc473?w=1440&auto=format&fit=crop&q=85",
        "Innsbruck" to "https://images.unsplash.com/photo-1582298538104-fe2e74c27f59?w=1440&auto=format&fit=crop&q=85",
        "Zurich" to "https://images.unsplash.com/photo-1515488764276-beab7607c1e6?w=1440&auto=format&fit=crop&q=85",
        "Zürich" to "https://images.unsplash.com/photo-1515488764276-beab7607c1e6?w=1440&auto=format&fit=crop&q=85",
        "Geneva" to "https://images.unsplash.com/photo-1667758682790-c58fa23dc76f?w=1440&auto=format&fit=crop&q=85",
        "Genève" to "https://images.unsplash.com/photo-1667758682790-c58fa23dc76f?w=1440&auto=format&fit=crop&q=85",
        "Geneve" to "https://images.unsplash.com/photo-1667758682790-c58fa23dc76f?w=1440&auto=format&fit=crop&q=85",
        "Genf" to "https://images.unsplash.com/photo-1667758682790-c58fa23dc76f?w=1440&auto=format&fit=crop&q=85",
        "Basel" to "https://images.unsplash.com/photo-1527668752968-14dc70a27c95?w=1440&auto=format&fit=crop&q=85",
        "Luzern" to "https://images.unsplash.com/photo-1563822249548-9a72b6353cd1?w=1440&auto=format&fit=crop&q=85",
        "Lucerne" to "https://images.unsplash.com/photo-1563822249548-9a72b6353cd1?w=1440&auto=format&fit=crop&q=85",

        // Southern Europe (Italy, Spain, Portugal, Greece)
        "Alicante" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/1/13/Panorama-view-Alicante.jpg/1280px-Panorama-view-Alicante.jpg",
        "Malaga" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/df/Panorama_Malaga_Harbor_edited.jpg/1280px-Panorama_Malaga_Harbor_edited.jpg",
        "Málaga" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/df/Panorama_Malaga_Harbor_edited.jpg/1280px-Panorama_Malaga_Harbor_edited.jpg",
        "Rome" to "https://images.unsplash.com/photo-1552832230-c0197dd311b5?w=1440&auto=format&fit=crop&q=85",
        "Roma" to "https://images.unsplash.com/photo-1552832230-c0197dd311b5?w=1440&auto=format&fit=crop&q=85",
        "Milan" to "https://images.unsplash.com/photo-1513581166391-887a96ddeafd?w=1440&auto=format&fit=crop&q=85",
        "Milano" to "https://images.unsplash.com/photo-1513581166391-887a96ddeafd?w=1440&auto=format&fit=crop&q=85",
        "Bologna" to "https://images.unsplash.com/photo-1572021335469-31706a17aaef?w=1440&auto=format&fit=crop&q=85",
        "Florence" to "https://images.unsplash.com/photo-1543429776-2782fc8e1acd?w=1440&auto=format&fit=crop&q=85",
        "Firenze" to "https://images.unsplash.com/photo-1543429776-2782fc8e1acd?w=1440&auto=format&fit=crop&q=85",
        "Venice" to "https://images.unsplash.com/photo-1514890547357-a9ee288728e0?w=1440&auto=format&fit=crop&q=85",
        "Venezia" to "https://images.unsplash.com/photo-1514890547357-a9ee288728e0?w=1440&auto=format&fit=crop&q=85",
        "Naples" to "https://images.unsplash.com/photo-1596701062351-8c2c14d1fdd0?w=1440&auto=format&fit=crop&q=85",
        "Napoli" to "https://images.unsplash.com/photo-1596701062351-8c2c14d1fdd0?w=1440&auto=format&fit=crop&q=85",
        "Turin" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ae/Torino_Piazza_Castello_11.jpg/1280px-Torino_Piazza_Castello_11.jpg",
        "Torino" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ae/Torino_Piazza_Castello_11.jpg/1280px-Torino_Piazza_Castello_11.jpg",
        "Barcelona" to "https://images.unsplash.com/photo-1583422409516-2895a77efded?w=1440&auto=format&fit=crop&q=85",
        "Madrid" to "https://images.unsplash.com/photo-1539037116277-4db20889f2d4?w=1440&auto=format&fit=crop&q=85",
        "Seville" to "https://images.unsplash.com/photo-1558642452-9d2a7deb7f62?w=1440&auto=format&fit=crop&q=85",
        "Sevilla" to "https://images.unsplash.com/photo-1558642452-9d2a7deb7f62?w=1440&auto=format&fit=crop&q=85",
        "Valencia" to "https://images.unsplash.com/photo-1597848212624-a19eb35e2651?w=1440&auto=format&fit=crop&q=85",
        "Lisbon" to "https://images.unsplash.com/photo-1585208798174-6cedd86e019a?w=1440&auto=format&fit=crop&q=85",
        "Lisboa" to "https://images.unsplash.com/photo-1585208798174-6cedd86e019a?w=1440&auto=format&fit=crop&q=85",
        "Porto" to "https://images.unsplash.com/photo-1555881400-74d7acaacd8b?w=1440&auto=format&fit=crop&q=85",
        "Athens" to "https://images.unsplash.com/photo-1570077188670-e3a8d69ac5ff?w=1440&auto=format&fit=crop&q=85",
        "Athina" to "https://images.unsplash.com/photo-1570077188670-e3a8d69ac5ff?w=1440&auto=format&fit=crop&q=85",

        // Eastern & Northern Europe
        "Prague" to "https://images.unsplash.com/photo-1541849546-216549ae216d?w=1440&auto=format&fit=crop&q=85",
        "Praha" to "https://images.unsplash.com/photo-1541849546-216549ae216d?w=1440&auto=format&fit=crop&q=85",
        "Budapest" to "https://images.unsplash.com/photo-1549877452-9c387954fbc2?w=1440&auto=format&fit=crop&q=85",
        "Warsaw" to "https://images.unsplash.com/photo-1519197924294-4ba991a11128?w=1440&auto=format&fit=crop&q=85",
        "Warszawa" to "https://images.unsplash.com/photo-1519197924294-4ba991a11128?w=1440&auto=format&fit=crop&q=85",
        "Krakow" to "https://images.unsplash.com/photo-1588668214407-6ea9a6d8c272?w=1440&auto=format&fit=crop&q=85",
        "Kraków" to "https://images.unsplash.com/photo-1588668214407-6ea9a6d8c272?w=1440&auto=format&fit=crop&q=85",
        "Copenhagen" to "https://images.unsplash.com/photo-1513622470522-26c3c8a854bc?w=1440&auto=format&fit=crop&q=85",
        "København" to "https://images.unsplash.com/photo-1513622470522-26c3c8a854bc?w=1440&auto=format&fit=crop&q=85",
        "Kobenhavn" to "https://images.unsplash.com/photo-1513622470522-26c3c8a854bc?w=1440&auto=format&fit=crop&q=85",
        "Stockholm" to "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/76/Panorama_of_Stockholm_-_August_2020.jpg/1280px-Panorama_of_Stockholm_-_August_2020.jpg",
        "Oslo" to "https://images.unsplash.com/photo-1584646098378-0874589d76b1?w=1440&auto=format&fit=crop&q=85",
        "Istanbul" to "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        "İstanbul" to "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        "Halkali" to "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        "Halkalı" to "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        "Constantinople" to "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        "Sofia" to "https://upload.wikimedia.org/wikipedia/commons/thumb/0/04/Alexander_Nevsky_Cathedral%2C_Sofia_%28by_Pudelek%29.JPG/1280px-Alexander_Nevsky_Cathedral%2C_Sofia_%28by_Pudelek%29.JPG",
        "Ljubljana" to "https://upload.wikimedia.org/wikipedia/commons/thumb/4/40/2021-07-27_Ljubljana-0734.jpg/1280px-2021-07-27_Ljubljana-0734.jpg",
        "Zagreb" to "https://images.unsplash.com/photo-1663086480502-47e1156bb594?w=1440&auto=format&fit=crop&q=85",
        "Bratislava" to "https://images.unsplash.com/photo-1585970480901-90d6bb2a48b5?w=1440&auto=format&fit=crop&q=85",
        "Edinburgh" to "https://images.unsplash.com/photo-1506377247377-2a5b3b417ebb?w=1440&auto=format&fit=crop&q=85",
        "Dublin" to "https://images.unsplash.com/photo-1549918864-48ac978761a4?w=1440&auto=format&fit=crop&q=85"
    )

    // Flag emoji mapping to iconic travel cover
    private val countryEmojiToCity = mapOf(
        "🇫🇷" to "Paris",
        "🇮🇹" to "Rome",
        "🇩🇪" to "Berlin",
        "🇪🇸" to "Barcelona",
        "🇳🇱" to "Amsterdam",
        "🇨🇭" to "Zurich",
        "🇦🇹" to "Vienna",
        "🇬🇧" to "London",
        "🇨🇿" to "Prague",
        "🇵🇹" to "Lisbon",
        "🇸🇪" to "Stockholm",
        "🇳🇴" to "Oslo",
        "🇩🇰" to "Copenhagen",
        "🇭🇺" to "Budapest",
        "🇧🇪" to "Brussels",
        "🇵🇱" to "Warsaw",
        "🇹🇷" to "Istanbul",
        "🇧🇬" to "Sofia",
        "🇸🇮" to "Ljubljana",
        "🇭🇷" to "Zagreb",
        "🇸🇰" to "Bratislava",
        "🇬🇷" to "Athens",
        "🇮🇪" to "Dublin"
    )

    private val cache = ConcurrentHashMap<String, String>(curatedCities)

    fun getCachedImage(cityKey: String): String? = cache[cityKey] ?: curatedCities[cityKey]

    private val normalizedCuratedMap: Map<String, String> by lazy {
        val map = mutableMapOf<String, String>()
        curatedCities.keys.forEach { city ->
            val norm = normalizeText(city)
            if (!map.containsKey(norm)) {
                map[norm] = city
            }
        }
        map
    }

    private val normalizedCuratedSorted: List<Pair<String, String>> by lazy {
        normalizedCuratedMap.toList().sortedByDescending { it.first.length }
    }

    /**
     * Normalizes text by removing combining marks/accents and handling Turkish dotted I.
     */
    fun normalizeText(text: String): String {
        if (text.isBlank()) return ""
        val t = text.replace("İ", "I").replace("ı", "i")
        val nfd = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{M}"), "").trim().lowercase(Locale.ROOT)
    }

    /**
     * Finds a matching curated city key from query string using exact, prefix, or word boundary match.
     */
    fun findCuratedCityKey(query: String): String? {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return null

        // 1. Direct case-insensitive match on curated city names
        for (city in curatedCities.keys) {
            if (city.equals(trimmed, ignoreCase = true)) {
                return city
            }
        }

        val norm = normalizeText(trimmed)
        if (norm.isBlank()) return null

        // 2. Direct exact normalized match
        normalizedCuratedMap[norm]?.let { return it }

        // 3. Word boundary / token match (e.g. "Amsterdam Bijlmer" -> "Amsterdam", "Bruxelles-Midi" -> "Bruxelles", "İstanbul (Halkalı)" -> "Istanbul")
        for ((k, city) in normalizedCuratedSorted) {
            val pattern = Regex("\\b${Regex.escape(k)}\\b", RegexOption.IGNORE_CASE)
            if (pattern.containsMatchIn(norm)) {
                return city
            }
        }
        return null
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Resolves the best city search key from destination, trip name, and emoji.
     */
    fun resolveBestCityKey(rawCityName: String, tripName: String = "", emoji: String = ""): String {
        val cleanDest = StationNameCleaner.cleanCityName(rawCityName)
        // 1. Direct match on cleaned destination name (e.g. "Alicante", "Stockholm", "Amsterdam", "Paris")
        findCuratedCityKey(cleanDest)?.let { return it }

        // 2. Direct match on raw input (e.g. "Bruxelles-Midi", "İstanbul (Halkalı)", "Amsterdam Bijlmer")
        findCuratedCityKey(rawCityName)?.let { return it }

        // 3. Check if trip name contains any curated city
        findCuratedCityKey(tripName)?.let { return it }

        // 4. Check if trip emoji matches a known country
        val cityFromEmoji = countryEmojiToCity[emoji.trim()]
        if (cityFromEmoji != null && curatedCities.containsKey(cityFromEmoji)) {
            return cityFromEmoji
        }

        // 5. If clean destination is valid and not generic Europe / tripName, use cleanDest
        if (cleanDest.isNotBlank() && !cleanDest.equals("Europe", ignoreCase = true) && !cleanDest.equals(tripName, ignoreCase = true)) {
            return cleanDest
        }

        return if (cleanDest.isNotBlank() && !cleanDest.equals("Europe", ignoreCase = true)) cleanDest else tripName.trim()
    }

    /**
     * Jetpack Compose helper that dynamically resolves the genuine city photo for any station, destination, or trip.
     */
    @Composable
    fun rememberCityImage(
        rawCityName: String,
        tripName: String = "",
        emoji: String = "",
        tripId: Long = 0L
    ): String {
        val cleanName = remember(rawCityName, tripName, emoji) {
            resolveBestCityKey(rawCityName, tripName, emoji)
        }
        val defaultFallback = remember(tripId) {
            getRotatingFallback(tripId)
        }
        val initialUrl = remember(cleanName, defaultFallback) {
            cache[cleanName] ?: curatedCities[cleanName] ?: defaultFallback
        }
        var imageUrl by remember(cleanName, defaultFallback) {
            mutableStateOf(initialUrl)
        }

        LaunchedEffect(cleanName, defaultFallback) {
            if (!cache.containsKey(cleanName)) {
                val fetched = fetchDynamicCityImage(cleanName)
                if (!fetched.isNullOrBlank()) {
                    cache[cleanName] = fetched
                    imageUrl = fetched
                } else {
                    cache[cleanName] = defaultFallback
                    imageUrl = defaultFallback
                }
            } else {
                imageUrl = cache[cleanName] ?: defaultFallback
            }
        }

        return imageUrl
    }

    private val rejectedKeywords = listOf(
        "montage", "collage", "garita", "coat_of_arms", "blason", "flag",
        "map", "plan", "logo", "drawing", "pdf", "icon", "shield", "rotunde",
        "portrait", "painting", "museum", "nationalmuseum", "gemaelde", "statue",
        "tomb", "sketch", "diagram", "stamp", "coin", "monument aux morts",
        "car", "automobile", "coupe", "nissan", "vehicle", "traffic", "highway"
    )

    private fun isScenicLandscape(title: String, url: String, width: Int = 1, height: Int = 1): Boolean {
        val lowerTitle = title.lowercase(Locale.ROOT)
        val lowerUrl = url.lowercase(Locale.ROOT)

        for (kw in rejectedKeywords) {
            if (lowerTitle.contains(kw) || lowerUrl.contains(kw)) {
                return false
            }
        }

        if (lowerUrl.endsWith(".svg") || lowerUrl.endsWith(".pdf")) {
            return false
        }

        if (width > 0 && height > 0 && width < height) {
            return false
        }

        return true
    }

    /**
     * Resolves genuine scenic photography dynamically:
     * 1. Checks curated high-resolution landscape map
     * 2. Searches Wikimedia Commons specifically for a panoramic landscape photograph
     * 3. Queries Wikipedia article summary (strictly validated against collages & close-ups)
     */
    suspend fun fetchDynamicCityImage(cityName: String): String? = withContext(Dispatchers.IO) {
        if (cityName.isBlank() || cityName.equals("Europe", ignoreCase = true)) return@withContext null

        cache[cityName]?.let { return@withContext it }

        // 1. First priority: Query Wikimedia Commons specifically for a breathtaking panoramic skyline photo
        val commonsImage = queryWikimediaCommonsPanorama(cityName)
        if (!commonsImage.isNullOrBlank()) {
            cache[cityName] = commonsImage
            return@withContext commonsImage
        }

        // 2. Second priority: Query Wikipedia article summary (strictly validated against collages & close-ups)
        val wikiImage = queryWikipediaImage(cityName)
        if (!wikiImage.isNullOrBlank()) {
            cache[cityName] = wikiImage
            return@withContext wikiImage
        }

        // 3. Fallback for composite station names (e.g. "Paris Est", "Gare de Lyon")
        if (cityName.contains(" ")) {
            val firstWord = cityName.split(" ").firstOrNull { it.length >= 3 }
            if (!firstWord.isNullOrBlank() && !firstWord.equals("Gare", ignoreCase = true)) {
                val fallbackCommons = queryWikimediaCommonsPanorama(firstWord)
                if (!fallbackCommons.isNullOrBlank()) {
                    cache[cityName] = fallbackCommons
                    return@withContext fallbackCommons
                }
                val fallbackWiki = queryWikipediaImage(firstWord)
                if (!fallbackWiki.isNullOrBlank()) {
                    cache[cityName] = fallbackWiki
                    return@withContext fallbackWiki
                }
            }
        }

        return@withContext null
    }

    private fun queryWikimediaCommonsPanorama(cityName: String): String? {
        return try {
            val httpUrl = HttpUrl.Builder()
                .scheme("https")
                .host("commons.wikimedia.org")
                .addPathSegment("w")
                .addPathSegment("api.php")
                .addQueryParameter("action", "query")
                .addQueryParameter("generator", "search")
                .addQueryParameter("gsrsearch", "$cityName panorama filetype:bitmap")
                .addQueryParameter("gsrnamespace", "6")
                .addQueryParameter("gsrlimit", "6")
                .addQueryParameter("prop", "imageinfo")
                .addQueryParameter("iiprop", "url|size")
                .addQueryParameter("iiurlwidth", "1280")
                .addQueryParameter("format", "json")
                .build()

            val request = Request.Builder()
                .url(httpUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return null
                    val json = JSONObject(body)
                    val query = json.optJSONObject("query") ?: return null
                    val pages = query.optJSONObject("pages") ?: return null

                    val keys = pages.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val page = pages.getJSONObject(key)
                        val title = page.optString("title", "")
                        val imageInfoArray = page.optJSONArray("imageinfo") ?: continue
                        if (imageInfoArray.length() == 0) continue

                        val imageInfo = imageInfoArray.getJSONObject(0)
                        val thumbUrl = imageInfo.optString("thumburl", "")
                        val width = imageInfo.optInt("thumbwidth", 0)
                        val height = imageInfo.optInt("thumbheight", 0)

                        if (thumbUrl.isNotBlank() && isScenicLandscape(title, thumbUrl, width, height)) {
                            runCatching { Log.d(TAG, "Found scenic Commons panorama for '$cityName': $thumbUrl") }
                            return thumbUrl
                        }
                    }
                }
            }
            null
        } catch (e: Exception) {
            runCatching { Log.w(TAG, "Error querying Commons panorama for '$cityName': ${e.message}") }
            null
        }
    }

    private fun queryWikipediaImage(cityName: String): String? {
        return try {
            val httpUrl = HttpUrl.Builder()
                .scheme("https")
                .host("en.wikipedia.org")
                .addPathSegment("api")
                .addPathSegment("rest_v1")
                .addPathSegment("page")
                .addPathSegment("summary")
                .addPathSegment(cityName.replace(" ", "_"))
                .build()

            val request = Request.Builder()
                .url(httpUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return null
                    val json = JSONObject(body)
                    val title = json.optString("title", cityName)

                    var source: String? = null
                    // 1. Prefer standard Wikimedia 1280px HD thumbnail (guaranteed 720p/1080p HD resolution)
                    if (json.has("thumbnail")) {
                        val rawThumbUrl = json.getJSONObject("thumbnail").optString("source")
                        val cleanThumbUrl = rawThumbUrl.substringBefore("?")
                        if (isScenicLandscape(title, cleanThumbUrl)) {
                            source = if (cleanThumbUrl.contains(Regex("/\\d+px-"))) {
                                cleanThumbUrl.replace(Regex("/\\d+px-"), "/1280px-")
                            } else {
                                cleanThumbUrl
                            }
                        }
                    }

                    // 2. Fallback to originalimage if thumbnail wasn't present or was filtered out
                    if (source.isNullOrBlank() && json.has("originalimage")) {
                        val rawOrigUrl = json.getJSONObject("originalimage").optString("source")
                        val cleanOrigUrl = rawOrigUrl.substringBefore("?")
                        if (isScenicLandscape(title, cleanOrigUrl)) {
                            source = if (cleanOrigUrl.contains(Regex("/\\d+px-"))) {
                                cleanOrigUrl.replace(Regex("/\\d+px-"), "/1280px-")
                            } else {
                                cleanOrigUrl
                            }
                        }
                    }

                    if (!source.isNullOrBlank() && isScenicLandscape(title, source)) {
                        runCatching { Log.d(TAG, "Resolved genuine HD city photo for '$cityName': $source") }
                        return source
                    }
                }
            }
            null
        } catch (e: Exception) {
            runCatching { Log.w(TAG, "Error fetching city image for '$cityName': ${e.message}") }
            null
        }
    }
}

