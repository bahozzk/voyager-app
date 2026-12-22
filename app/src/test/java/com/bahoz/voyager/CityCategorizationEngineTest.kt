package com.bahoz.voyager

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CityCategorizationEngine
import com.bahoz.voyager.core.utils.StationNameBeautifier
import com.bahoz.voyager.data.remote.dto.MatchDto
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CityCategorizationEngineTest {

    @Test
    fun normalizeDiacritics_removesAccentsAndSpecialCharacters() {
        assertEquals("geneve", CityCategorizationEngine.normalizeDiacritics("Genève"))
        assertEquals("zurich", CityCategorizationEngine.normalizeDiacritics("Zürich"))
        assertEquals("munchen", CityCategorizationEngine.normalizeDiacritics("München"))
        assertEquals("chambery", CityCategorizationEngine.normalizeDiacritics("Chambéry"))
        assertEquals("chamartin", CityCategorizationEngine.normalizeDiacritics("Chamartín"))
        assertEquals("kobenhavn", CityCategorizationEngine.normalizeDiacritics("København"))
        assertEquals("warszawa", CityCategorizationEngine.normalizeDiacritics("Warszawa"))
        assertEquals("krakow", CityCategorizationEngine.normalizeDiacritics("Kraków"))
    }

    @Test
    fun cityAliasRegistry_resolvesEuropeanCityAliases() {
        assertEquals("Milano", CityAliasRegistry.resolveQueryForApi("Milan"))
        assertEquals("Milano", CityAliasRegistry.resolveQueryForApi("milan"))
        assertEquals("Wien", CityAliasRegistry.resolveQueryForApi("Vienna"))
        assertEquals("Wien", CityAliasRegistry.resolveQueryForApi("Vienne"))
        assertEquals("Köln", CityAliasRegistry.resolveQueryForApi("Cologne"))
        assertEquals("Köln", CityAliasRegistry.resolveQueryForApi("Koln"))
        assertEquals("München", CityAliasRegistry.resolveQueryForApi("Munich"))
        assertEquals("Bruxelles", CityAliasRegistry.resolveQueryForApi("Brussels"))
        assertEquals("Bruxelles", CityAliasRegistry.resolveQueryForApi("Bruxelles"))
        assertEquals("Praha", CityAliasRegistry.resolveQueryForApi("Prague"))
        assertEquals("Firenze", CityAliasRegistry.resolveQueryForApi("Florence"))
        assertEquals("Venezia", CityAliasRegistry.resolveQueryForApi("Venice"))
        assertEquals("London", CityAliasRegistry.resolveQueryForApi("London"))
    }

    @Test
    fun deterministicScoring_calculatesPointsCorrectly() {
        // 1. Prefix match (+1000)
        val prefixScore = CityCategorizationEngine.scoreStation(
            stationName = "Grenoble",
            cityName = "Grenoble",
            importance = 0.8,
            normQ = "gre"
        )
        // 1000 + 0.8 * 5000 = 5000.0
        assertEquals(5000.0, prefixScore, 0.01)

        // 2. Token prefix match (+600)
        val tokenScore = CityCategorizationEngine.scoreStation(
            stationName = "Grenoble Universités - Gières",
            cityName = null,
            importance = 0.5,
            normQ = "gieres"
        )
        // 600 + 0.5 * 5000 = 3100.0
        assertEquals(3100.0, tokenScore, 0.01)

        // Sub-token match in compound bilingual name (+600)
        val compoundScore = CityCategorizationEngine.scoreStation(
            stationName = "Alicante/Alacant-Terminal",
            cityName = null,
            importance = 0.7,
            normQ = "alacant"
        )
        // 600 + 0.7 * 5000 = 4100.0
        assertEquals(4100.0, compoundScore, 0.01)

        // 3. Substring match (+300)
        val substringScore = CityCategorizationEngine.scoreStation(
            stationName = "Paris Gare de Lyon",
            cityName = "Paris",
            importance = 0.1,
            normQ = "yon"
        )
        // 300 + 0.1 * 5000 = 800.0
        assertEquals(800.0, substringScore, 0.01)

        // Importance multiplier separates high importance hubs
        val highImportanceParis = CityCategorizationEngine.scoreStation("Paris Gare de Lyon", "Paris", 0.95, "par")
        val lowImportanceParay = CityCategorizationEngine.scoreStation("Paray-le-Monial", "Paray-le-Monial", 0.02, "par")
        assertTrue(highImportanceParis > lowImportanceParay)
    }

    @Test
    fun caseA_multipleStationsProducesCategoryHeaderAndAllChildrenWithoutLoss() {
        val rawStations = listOf(
            Station(
                id = "station_grenoble_main",
                name = "Grenoble",
                cityName = "Grenoble",
                countryCode = "FR",
                latitude = 45.1913,
                longitude = 5.7144,
                importance = 0.85
            ),
            Station(
                id = "station_grenoble_gieres",
                name = "Grenoble Universités - Gières",
                cityName = "Gières",
                countryCode = "FR",
                latitude = 45.1856,
                longitude = 5.7825,
                importance = 0.50
            )
        )

        val processed = CityCategorizationEngine.process(
            rawStations = rawStations,
            query = "Gre",
            transitMode = TransitMode.TRAIN
        )

        // Should produce:
        // 1. Header: "Grenoble (All Stations)"
        // 2. Child 1: "Grenoble" (Main station - NEVER swallowed because no specific terminals exist!)
        // 3. Child 2: "Grenoble Universités - Gières"
        assertEquals(3, processed.size)

        // 1. Header verification
        val header = processed[0]
        assertTrue(header.isCityGroupHeader)
        assertFalse(header.isChildStation)
        assertEquals("Grenoble (All Stations)", header.name)
        assertEquals("FR", header.countryCode)
        assertEquals("station_grenoble_main", header.id)
        assertNull(header.subtitleLocation)

        // 2. Main Child verification (Zero-Loss Rule)
        val childMain = processed[1]
        assertFalse(childMain.isCityGroupHeader)
        assertTrue(childMain.isChildStation)
        assertEquals("Grenoble", childMain.name)
        assertEquals("station_grenoble_main", childMain.id)
        assertNull(childMain.subtitleLocation)

        // 3. Second Child verification
        val childSecond = processed[2]
        assertFalse(childSecond.isCityGroupHeader)
        assertTrue(childSecond.isChildStation)
        assertEquals("Grenoble Universités - Gières", childSecond.name)
        assertEquals("station_grenoble_gieres", childSecond.id)
        assertNull(childSecond.subtitleLocation)
    }

    @Test
    fun caseB_singleStationProducesStandaloneStationWithLocationSubtitle() {
        val rawStations = listOf(
            Station(
                id = "station_chambery",
                name = "Chambéry - Challes-les-Eaux",
                cityName = "Chambéry",
                countryCode = "FR",
                latitude = 45.5714,
                longitude = 5.9189,
                importance = 0.70
            )
        )

        val processed = CityCategorizationEngine.process(
            rawStations = rawStations,
            query = "Cham",
            transitMode = TransitMode.TRAIN
        )

        assertEquals(1, processed.size)

        val standalone = processed[0]
        assertFalse(standalone.isCityGroupHeader)
        assertFalse(standalone.isChildStation)
        assertEquals("Chambéry - Challes-les-Eaux", standalone.name)
        assertEquals("Chambéry, FR", standalone.subtitleLocation)
    }

    @Test
    fun strictEuropeanCountryWhitelist_discardsNonEuropeanStops() {
        val nonEuropeanStations = listOf(
            Station(
                id = "br_rio_paris",
                name = "Paris, - Rio de Janeiro",
                cityName = "Rio de Janeiro",
                countryCode = "BR",
                latitude = -22.8647,
                longitude = -43.2481,
                importance = 0.05
            ),
            Station(
                id = "us_tx_paris",
                name = "Paris",
                cityName = "Paris",
                countryCode = "US",
                latitude = 33.6617,
                longitude = -95.5555,
                importance = 0.05
            )
        )

        // Querying non-hub text
        val processed = CityCategorizationEngine.process(nonEuropeanStations, "Rio", TransitMode.TRAIN)
        assertTrue(processed.isEmpty())

        assertFalse(CityCategorizationEngine.isEuropeanCountry("BR"))
        assertFalse(CityCategorizationEngine.isEuropeanCountry("US"))
        assertFalse(CityCategorizationEngine.isEuropeanCountry("CO"))
        assertFalse(CityCategorizationEngine.isEuropeanCountry("CA"))
        assertTrue(CityCategorizationEngine.isEuropeanCountry("FR"))
        assertTrue(CityCategorizationEngine.isEuropeanCountry("DE"))
        assertTrue(CityCategorizationEngine.isEuropeanCountry("IT"))
        assertTrue(CityCategorizationEngine.isEuropeanCountry("ES"))
        assertTrue(CityCategorizationEngine.isEuropeanCountry("CH"))
    }

    @Test
    fun matchDto_hasHeavyRailMode_filtersBusOnlyStops() {
        val busOnlyMatch = MatchDto(
            id = "bus_stop_1",
            name = "Paris",
            lat = 48.85,
            lon = 2.34,
            country = "FR",
            score = 10.0,
            importance = 0.001,
            type = "STOP",
            modes = listOf("BUS", "COACH")
        )
        assertFalse(busOnlyMatch.hasHeavyRailMode())

        val tramOnlyMatch = MatchDto(
            id = "tram_stop_1",
            name = "Paris",
            lat = 48.85,
            lon = 2.34,
            country = "FR",
            score = 10.0,
            importance = 0.001,
            type = "STOP",
            modes = listOf("TRAM")
        )
        assertFalse(tramOnlyMatch.hasHeavyRailMode())

        val trainMatch = MatchDto(
            id = "train_stop_1",
            name = "Paris Gare du Nord",
            lat = 48.8809,
            lon = 2.3553,
            country = "FR",
            score = 10.0,
            importance = 0.98,
            type = "STOP",
            modes = listOf("HIGHSPEED_RAIL", "REGIONAL_RAIL", "BUS")
        )
        assertTrue(trainMatch.hasHeavyRailMode())

        val emptyModesMatch = MatchDto(
            id = "unknown_stop_1",
            name = "Unknown Stop",
            lat = 48.85,
            lon = 2.34,
            country = "FR",
            score = 10.0,
            importance = 0.001,
            type = "STOP",
            modes = emptyList()
        )
        // Permissive rail filtering: empty/null modes are treated as valid railway stops!
        assertTrue(emptyModesMatch.isPermissiveRailStop())
        assertTrue(emptyModesMatch.hasHeavyRailMode())

        val nullModesMatch = MatchDto(
            id = "unknown_stop_2",
            name = "Unknown Stop 2",
            lat = 48.85,
            lon = 2.34,
            country = "ES",
            score = 10.0,
            importance = 0.001,
            type = "STOP",
            modes = null
        )
        assertTrue(nullModesMatch.isPermissiveRailStop())
    }

    @Test
    fun stationNameBeautifier_mapsCrypticNamesToAuthenticNativeNames() {
        assertEquals("Paris Gare de l'Est", StationNameBeautifier.beautify("Paris-Est"))
        assertEquals("Paris Gare de l'Est", StationNameBeautifier.beautify("Paris Est"))
        assertEquals("Paris Gare du Nord", StationNameBeautifier.beautify("Paris Nord"))
        assertEquals("Paris Gare de Lyon", StationNameBeautifier.beautify("Paris-Gare-de-Lyon"))
        assertEquals("Paris Gare Montparnasse", StationNameBeautifier.beautify("Paris-Montparnasse"))
        assertEquals("Paris Gare Saint-Lazare", StationNameBeautifier.beautify("Gare de Paris Saint-Lazare"))
        assertEquals("Aéroport Charles de Gaulle (CDG) TGV", StationNameBeautifier.beautify("Aéroport Charles de Gaulle 2 TGV"))
        assertEquals("Berlin Hauptbahnhof", StationNameBeautifier.beautify("Berlin Hbf"))
        assertEquals("Wien Hauptbahnhof", StationNameBeautifier.beautify("Wien Hbf"))
    }

    @Test
    fun searchingParis_yieldsCleanHeaderAndTerminalsWithoutBareDuplicate() {
        // Raw incoming stations simulating MOTIS return with duplicates ("Paris" and "PARIS")
        val pollutedRaw = listOf(
            Station(
                id = "motis_paris_node_1",
                name = "Paris",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8534,
                longitude = 2.3483,
                importance = 0.50
            ),
            Station(
                id = "motis_paris_node_2",
                name = "PARIS",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8535,
                longitude = 2.3484,
                importance = 0.40
            ),
            Station(
                id = "motis_paris_est",
                name = "Paris-Est",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8767,
                longitude = 2.3584,
                importance = 0.80
            ),
            Station(
                id = "motis_paris_lyon",
                name = "Paris Gare de Lyon",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8443,
                longitude = 2.3730,
                importance = 0.95
            ),
            Station(
                id = "motis_paris_nord",
                name = "Paris Gare du Nord",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8809,
                longitude = 2.3553,
                importance = 0.94
            )
        )

        val processed = CityCategorizationEngine.process(pollutedRaw, "paris", TransitMode.TRAIN)

        // 1. First item MUST be the parent category header
        assertTrue(processed.isNotEmpty())
        val header = processed[0]
        assertTrue(header.isCityGroupHeader)
        assertEquals("Paris (All Stations)", header.name)

        // 2. Child stations must be terminals
        val childNames = processed.drop(1).map { it.name }

        assertTrue(childNames.contains("Paris Gare de Lyon"))
        assertTrue(childNames.contains("Paris Gare du Nord"))
        assertTrue(childNames.contains("Paris Gare de l'Est"))

        // ZERO bare "Paris" or "PARIS" entries!
        assertFalse(childNames.any { it.equals("Paris", ignoreCase = true) })

        // Check deduplication: No duplicate station names
        val normalizedChildNames = childNames.map { CityCategorizationEngine.normalizeDiacritics(it) }
        assertEquals(normalizedChildNames.size, normalizedChildNames.distinct().size)
    }

    @Test
    fun geoDeduplication_mergesStationsWithin750m_andKeepsBilingualNames() {
        val brusselsStations = listOf(
            Station(
                id = "station_bxl_short",
                name = "Bruxelles Midi",
                cityName = "Bruxelles",
                countryCode = "BE",
                latitude = 50.8360,
                longitude = 4.3360,
                importance = 0.90
            ),
            Station(
                id = "station_bxl_bilingual",
                name = "Bruxelles-Midi / Brussel-Zuid",
                cityName = "Bruxelles",
                countryCode = "BE",
                latitude = 50.8357,
                longitude = 4.3365,
                importance = 0.95
            )
        )

        val processed = CityCategorizationEngine.process(brusselsStations, "midi", TransitMode.TRAIN)

        // Distance is ~40 meters <= 750 meters. Must merge into 1 single station item!
        assertEquals(1, processed.size)
        val unified = processed[0]
        assertEquals("Bruxelles-Midi / Brussel-Zuid", unified.name)
        assertTrue(unified.alternativeNames.contains("Bruxelles Midi"))

        // Amsterdam Centraal deduplication test
        val amsterdamStations = listOf(
            Station(
                id = "ams_1",
                name = "Amsterdam Centraal",
                cityName = "Amsterdam",
                countryCode = "NL",
                latitude = 52.3791,
                longitude = 4.9003,
                importance = 0.95
            ),
            Station(
                id = "ams_2",
                name = "Amsterdam, Centraal",
                cityName = "Amsterdam",
                countryCode = "NL",
                latitude = 52.3792,
                longitude = 4.9004,
                importance = 0.90
            )
        )
        val amsProcessed = CityCategorizationEngine.process(amsterdamStations, "amsterdam", TransitMode.TRAIN)
        assertEquals(1, amsProcessed.size)
        assertEquals("Amsterdam Centraal", amsProcessed[0].name)
    }

    @Test
    fun universalMatching_matchesSubtokensAndCompoundNames() {
        val stations = listOf(
            Station(
                id = "station_grenoble_gieres",
                name = "Grenoble Universités - Gières",
                cityName = "Gières",
                countryCode = "FR",
                latitude = 45.1856,
                longitude = 5.7825,
                importance = 0.50
            ),
            Station(
                id = "station_alicante",
                name = "Alicante/Alacant-Terminal",
                cityName = "Alicante",
                countryCode = "ES",
                latitude = 38.3447,
                longitude = -0.4955,
                importance = 0.85
            )
        )

        // Query "gieres" matches sub-token "Gières"
        val gieresResult = CityCategorizationEngine.process(stations, "gieres", TransitMode.TRAIN)
        assertEquals(1, gieresResult.size)
        assertEquals("Grenoble Universités - Gières", gieresResult[0].name)

        // Query "alacant" matches sub-token "Alacant"
        val alacantResult = CityCategorizationEngine.process(stations, "alacant", TransitMode.TRAIN)
        assertEquals(1, alacantResult.size)
        assertEquals("Alicante/Alacant-Terminal", alacantResult[0].name)

        // Query "alicante" matches prefix "Alicante"
        val alicanteResult = CityCategorizationEngine.process(stations, "alicante", TransitMode.TRAIN)
        assertEquals(1, alicanteResult.size)
        assertEquals("Alicante/Alacant-Terminal", alicanteResult[0].name)
    }

    @Test
    fun nativeStationNames_arePreservedExactly() {
        val rawStations = listOf(
            Station(
                id = "berlin_hbf",
                name = "Berlin Hauptbahnhof",
                cityName = "Berlin",
                countryCode = "DE",
                latitude = 52.5251,
                longitude = 13.3694,
                importance = 0.98
            ),
            Station(
                id = "berlin_ost",
                name = "Berlin Ostbahnhof",
                cityName = "Berlin",
                countryCode = "DE",
                latitude = 52.5108,
                longitude = 13.4348,
                importance = 0.88
            ),
            Station(
                id = "amsterdam_cs",
                name = "Amsterdam Centraal",
                cityName = "Amsterdam",
                countryCode = "NL",
                latitude = 52.3791,
                longitude = 4.9003,
                importance = 0.95
            )
        )

        val processed = CityCategorizationEngine.process(rawStations, "ber", TransitMode.TRAIN)
        assertEquals("Berlin (All Stations)", processed[0].name)
        assertEquals("Berlin Hauptbahnhof", processed[1].name)
        assertEquals("Berlin Ostbahnhof", processed[2].name)
    }

    @Test
    fun brussels_clustersSubMunicipalitiesUnderSingleTopPinnedCategory() {
        val brusselsStations = listOf(
            Station(
                id = "be_midi",
                name = "Bruxelles Midi",
                cityName = "Saint-Gilles", // Suburban municipality
                countryCode = "BE",
                latitude = 50.8357,
                longitude = 4.3365,
                importance = 0.95
            ),
            Station(
                id = "be_nord",
                name = "Bruxelles-Nord",
                cityName = "Schaerbeek", // Suburban municipality
                countryCode = "BE",
                latitude = 50.8600,
                longitude = 4.3600,
                importance = 0.90
            ),
            Station(
                id = "be_lux",
                name = "Bruxelles-Luxembourg",
                cityName = "Ixelles", // Suburban municipality
                countryCode = "BE",
                latitude = 50.8380,
                longitude = 4.3730,
                importance = 0.85
            )
        )

        val processed = CityCategorizationEngine.process(brusselsStations, "bruxelles", TransitMode.TRAIN)

        // 1. Index 0 MUST be the single category header: "Bruxelles (All Stations)"
        assertEquals(1, processed.count { it.isCityGroupHeader })
        val header = processed[0]
        assertTrue(header.isCityGroupHeader)
        assertEquals("Bruxelles (All Stations)", header.name)

        // 2. Child stations must follow immediately
        val childNames = processed.filter { it.isChildStation }.map { it.name }
        assertEquals(3, childNames.size)
        assertTrue(childNames.contains("Bruxelles-Midi / Brussel-Zuid") || childNames.contains("Bruxelles Midi"))
        assertTrue(childNames.contains("Bruxelles-Nord"))
        assertTrue(childNames.contains("Bruxelles-Luxembourg"))
    }

    @Test
    fun enforceSingleTopPinnedCategory_secondaryMultiStationCityBecomesStandaloneItems() {
        val stations = listOf(
            Station("ber_1", "Berlin Hauptbahnhof", cityName = "Berlin", countryCode = "DE", importance = 0.98, latitude = 52.5, longitude = 13.3),
            Station("ber_2", "Berlin Ostbahnhof", cityName = "Berlin", countryCode = "DE", importance = 0.85, latitude = 52.5, longitude = 13.4),
            // Another city that also matches "ber" with 2 stations
            Station("bern_1", "Bern", cityName = "Bern", countryCode = "CH", importance = 0.70, latitude = 46.948, longitude = 7.447),
            Station("bern_2", "Bern Europaplatz", cityName = "Bern", countryCode = "CH", importance = 0.50, latitude = 46.940, longitude = 7.410)
        )

        val processed = CityCategorizationEngine.process(stations, "ber", TransitMode.TRAIN)

        // There must be EXACTLY ONE category header
        val headers = processed.filter { it.isCityGroupHeader }
        assertEquals(1, headers.size)
        assertEquals("Berlin (All Stations)", headers[0].name)
        assertEquals(processed[0], headers[0]) // Strictly at Index 0!

        // Bern stations must be standalone (not child stations, not header)
        val bernStations = processed.filter { it.name.startsWith("Bern") }
        assertEquals(2, bernStations.size)
        assertTrue(bernStations.all { !it.isCityGroupHeader && !it.isChildStation && it.subtitleLocation != null })
    }

    @Test
    fun multilingualAliases_bruxellesQueryMatchesBrusselsFlixbusStations() {
        val flixStations = listOf(
            Station("city_bru", "Brussels", cityName = "Brussels", countryCode = "BE", latitude = 50.85, longitude = 4.35, importance = 150.0),
            Station("st_north", "Brussels-North station", cityName = "Brussels", countryCode = "BE", latitude = 50.86, longitude = 4.36, importance = 50.0),
            Station("st_south", "Brussels South (Gare du Midi)", cityName = "Brussels", countryCode = "BE", latitude = 50.83, longitude = 4.33, importance = 50.0)
        )

        // User typed "bruxelles" in French
        val processed = CityCategorizationEngine.process(flixStations, "bruxelles", TransitMode.BUS)
        assertTrue("Expected non-empty results for 'bruxelles' matching 'Brussels'", processed.isNotEmpty())

        val header = processed.firstOrNull { it.isCityGroupHeader }
        assertNotNull("Expected an (All Stations) header for Brussels", header)
        assertTrue("Header should contain Brussels or Bruxelles", header!!.name.contains("Brussels") || header.name.contains("Bruxelles"))

        val childNames = processed.filter { it.isChildStation }.map { it.name }
        assertTrue("Expected Brussels-North station in results", childNames.any { it.contains("North") })
    }

    @Test
    fun multilingualAliases_brusselsQueryMatchesBruxellesMidiTrainStation() {
        val trainStations = listOf(
            Station("rail_midi", "Bruxelles-Midi", cityName = "Bruxelles", countryCode = "BE", latitude = 50.83, longitude = 4.33, importance = 0.95),
            Station("rail_nord", "Bruxelles-Nord", cityName = "Bruxelles", countryCode = "BE", latitude = 50.86, longitude = 4.36, importance = 0.90)
        )

        // User typed "brussels" in English
        val processed = CityCategorizationEngine.process(trainStations, "brussels", TransitMode.TRAIN)
        assertTrue("Expected non-empty results for 'brussels' matching 'Bruxelles'", processed.isNotEmpty())
        assertEquals(3, processed.size) // 1 header + 2 children
    }
}
