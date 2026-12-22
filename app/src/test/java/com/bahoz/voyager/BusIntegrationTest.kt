package com.bahoz.voyager

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CityCategorizationEngine
import com.bahoz.voyager.core.utils.FlixbusSanitizer
import com.bahoz.voyager.data.remote.FlixbusApiService
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class BusIntegrationTest {

    private lateinit var flixbusApi: FlixbusApiService

    @Before
    fun setUp() {
        val okHttpClient = OkHttpClient.Builder()
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(FlixbusApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        flixbusApi = retrofit.create(FlixbusApiService::class.java)
    }

    @Test
    fun testFlixbusAutocomplete_bruxellesQueryReturnsBrussels() = runBlocking {
        val canonical = CityAliasRegistry.resolveQueryForApi("bruxelles")
        val cities = flixbusApi.autocompleteCities(query = canonical, lang = "en")
        assertFalse("Expected cities for 'bruxelles' / '$canonical'", cities.isEmpty())

        val brussels = cities.firstOrNull { it.name.equals("Brussels", ignoreCase = true) }
        assertNotNull("Expected Brussels in autocomplete results", brussels)
        assertTrue("Expected valid city UUID", !brussels?.id.isNullOrBlank())
    }

    @Test
    fun testFlixbusSearchTrips_brusselsToAmsterdam_hasTrips() = runBlocking {
        // Brussels city UUID: 40de6287-8646-11e6-9066-549f350fcb0c
        // Amsterdam city UUID: 40dde3b8-8646-11e6-9066-549f350fcb0c
        val brusselsCityId = "40de6287-8646-11e6-9066-549f350fcb0c"
        val amsterdamCityId = "40dde3b8-8646-11e6-9066-549f350fcb0c"

        val searchDate = LocalDate.now().plusDays(2).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        val response = flixbusApi.searchTrips(
            fromCityId = brusselsCityId,
            toCityId = amsterdamCityId,
            departureDate = searchDate
        )

        val results = response.trips?.flatMap { it.results?.values.orEmpty() }
        assertNotNull("Trips results must not be null", results)
        assertFalse("Expected bus journeys from Brussels to Amsterdam for $searchDate", results.isNullOrEmpty())
        assertTrue("Expected at least 5 trips between Brussels and Amsterdam", (results?.size ?: 0) >= 5)
    }

    @Test
    fun testFlixbusSearchTrips_parisToLyon_hasTrips() = runBlocking {
        // Paris city UUID: 40de8964-8646-11e6-9066-549f350fcb0c
        // Lyon city UUID: 40df89c1-8646-11e6-9066-549f350fcb0c
        val parisCityId = "40de8964-8646-11e6-9066-549f350fcb0c"
        val lyonCityId = "40df89c1-8646-11e6-9066-549f350fcb0c"

        val searchDate = LocalDate.now().plusDays(2).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        val response = flixbusApi.searchTrips(
            fromCityId = parisCityId,
            toCityId = lyonCityId,
            departureDate = searchDate
        )

        val results = response.trips?.flatMap { it.results?.values.orEmpty() }
        assertNotNull("Trips results must not be null", results)
        assertFalse("Expected bus journeys from Paris to Lyon for $searchDate", results.isNullOrEmpty())
        assertTrue("Expected at least 5 trips between Paris and Lyon", (results?.size ?: 0) >= 5)
    }

    @Test
    fun testCitySanitizationAndResolution_handlesComplexTerminals() = runBlocking {
        val testCases = listOf(
            "Brussels-North station" to "Brussels",
            "Brussels South (Gare du Midi)" to "Brussels",
            "Bruxelles (All Stations)" to "Brussels",
            "Paris Bercy Seine" to "Paris",
            "Lyon Perrache" to "Lyon",
            "Amsterdam Sloterdijk" to "Amsterdam"
        )

        for ((inputName, expectedCity) in testCases) {
            val clean = FlixbusSanitizer.sanitizeCityNameForFlixbus(inputName)
            val canonical = CityAliasRegistry.resolveQueryForApi(clean)
            val extracted = CityCategorizationEngine.extractCityFromStationName(inputName)

            val candidates = listOf(canonical, clean, extracted, inputName).distinct()
            var matchedCityName: String? = null

            for (cand in candidates) {
                val res = flixbusApi.autocompleteCities(query = cand, lang = "en")
                if (res.isNotEmpty() && !res.first().id.isNullOrBlank()) {
                    matchedCityName = res.first().name
                    break
                }
            }

            assertNotNull("Failed to resolve city for: $inputName", matchedCityName)
            assertTrue(
                "Expected $expectedCity for '$inputName' but got '$matchedCityName'",
                matchedCityName?.contains(expectedCity, ignoreCase = true) == true
            )
        }
    }
}
