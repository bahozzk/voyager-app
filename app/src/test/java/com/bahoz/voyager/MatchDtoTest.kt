package com.bahoz.voyager

import com.bahoz.voyager.data.remote.dto.AreaDto
import com.bahoz.voyager.data.remote.dto.FlixCityDto
import com.bahoz.voyager.data.remote.dto.FlixCityNestedDto
import com.bahoz.voyager.data.remote.dto.FlixCountryNestedDto
import com.bahoz.voyager.data.remote.dto.FlixLocationDto
import com.bahoz.voyager.data.remote.dto.FlixStationAutocompleteDto
import com.bahoz.voyager.data.remote.dto.MatchDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchDtoTest {

    @Test
    fun toDomain_extractsCityFromDefaultArea() {
        val dto = MatchDto(
            id = "fr-idfm_73626",
            name = "Paris Gare de Lyon",
            lat = 48.8443,
            lon = 2.3730,
            country = "fr",
            score = 100.0,
            importance = 0.95,
            type = "STOP",
            areas = listOf(
                AreaDto(name = "France", adminLevel = 2.0, default = false),
                AreaDto(name = "Île-de-France", adminLevel = 4.0, default = false),
                AreaDto(name = "Paris", adminLevel = 8.0, default = true, unique = true)
            )
        )

        val station = dto.toDomain()

        assertEquals("Paris Gare de Lyon", station.name)
        assertEquals("Paris", station.cityName)
        assertEquals("FR", station.countryCode)
        assertEquals("Paris, FR", station.subtitleLocation)
        assertEquals(48.8443, station.latitude, 0.0001)
        assertEquals(2.3730, station.longitude, 0.0001)
    }

    @Test
    fun toDomain_extractsCityFromAdminLevel8WhenDefaultIsFalse() {
        val dto = MatchDto(
            id = "de-db_8011160",
            name = "Berlin Hauptbahnhof",
            lat = 52.5255,
            lon = 13.3695,
            country = "de",
            score = 90.0,
            importance = 0.9,
            type = "STOP",
            areas = listOf(
                AreaDto(name = "Deutschland", adminLevel = 2.0, default = false),
                AreaDto(name = "Berlin", adminLevel = 8.0, default = false)
            )
        )

        val station = dto.toDomain()

        assertEquals("Berlin Hauptbahnhof", station.name)
        assertEquals("Berlin", station.cityName)
        assertEquals("DE", station.countryCode)
        assertEquals("Berlin, DE", station.subtitleLocation)
    }

    @Test
    fun toDomain_fallsBackToAdminLevel7WhenAdminLevel8Missing() {
        val dto = MatchDto(
            id = "test-id",
            name = "Small Station",
            lat = 45.0,
            lon = 5.0,
            country = "fr",
            score = 50.0,
            importance = 0.5,
            type = "STOP",
            areas = listOf(
                AreaDto(name = "Region", adminLevel = 4.0, default = false),
                AreaDto(name = "District City", adminLevel = 7.0, default = false)
            )
        )

        val station = dto.toDomain()

        assertEquals("Small Station", station.name)
        assertEquals("District City", station.cityName)
        assertEquals("FR", station.countryCode)
        assertEquals("District City, FR", station.subtitleLocation)
    }

    @Test
    fun toDomain_preservesNativeStationName() {
        val dto = MatchDto(
            id = "it-milano",
            name = "Milano Centrale",
            lat = 45.487,
            lon = 9.205,
            country = "it",
            score = 95.0,
            importance = 0.88,
            type = "STOP",
            areas = listOf(
                AreaDto(name = "Milano", adminLevel = 8.0, default = true)
            )
        )

        val station = dto.toDomain()

        assertEquals("Milano Centrale", station.name)
        assertEquals("Milano", station.cityName)
        assertEquals("IT", station.countryCode)
    }

    @Test
    fun flixCityDto_toDomain_mapsCleanly() {
        val cityDto = FlixCityDto(
            id = "city-paris-id",
            name = "Paris",
            score = 60.0,
            country = "fr",
            location = FlixLocationDto(lat = 48.835, lon = 2.380)
        )

        val station = cityDto.toDomain()

        assertEquals("city-paris-id", station.id)
        assertEquals("Paris", station.name)
        assertEquals("Paris", station.cityName)
        assertEquals("FR", station.countryCode)
        assertEquals("Paris, FR", station.subtitleLocation)
        assertEquals(48.835, station.latitude, 0.001)
    }

    @Test
    fun flixStationAutocompleteDto_toDomain_mapsCleanly() {
        val stationDto = FlixStationAutocompleteDto(
            id = "station-bercy-id",
            name = "Paris (Bercy Seine)",
            city = FlixCityNestedDto(id = "city-paris-id", name = "Paris"),
            country = FlixCountryNestedDto(code = "fr", name = "France"),
            location = FlixLocationDto(lat = 48.8353, lon = 2.3805),
            score = 25.0
        )

        val station = stationDto.toDomain()

        assertEquals("station-bercy-id", station.id)
        assertEquals("Paris (Bercy Seine)", station.name)
        assertEquals("Paris", station.cityName)
        assertEquals("FR", station.countryCode)
        assertEquals("Paris, FR", station.subtitleLocation)
        assertEquals(48.8353, station.latitude, 0.0001)
    }
}
