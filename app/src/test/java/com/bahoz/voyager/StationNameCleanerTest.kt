package com.bahoz.voyager

import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameCleaner
import org.junit.Assert.assertEquals
import org.junit.Test

class StationNameCleanerTest {

    @Test
    fun cleanCityName_stripsStationArtifactsAndTerminals() {
        assertEquals("Alicante", StationNameCleaner.cleanCityName("Alicante-termino"))
        assertEquals("Alicante", StationNameCleaner.cleanCityName("Alicante Termino"))
        assertEquals("Grenoble", StationNameCleaner.cleanCityName("Grenoble"))
        assertEquals("Paris", StationNameCleaner.cleanCityName("Paris Gare de Lyon"))
        assertEquals("Paris", StationNameCleaner.cleanCityName("Paris-Nord"))
        assertEquals("Stockholm", StationNameCleaner.cleanCityName("Stockholm C"))
        assertEquals("Malaga", StationNameCleaner.cleanCityName("Malaga Maria Zambrano"))
        assertEquals("Frankfurt", StationNameCleaner.cleanCityName("Frankfurt(Main)Hbf"))
        assertEquals("Wien", StationNameCleaner.cleanCityName("Wien Hbf (U)"))
        assertEquals("Barcelona", StationNameCleaner.cleanCityName("Barcelona-Sants"))
        assertEquals("Barcelona", StationNameCleaner.cleanCityName("Estación de tren Barcelona-Sants"))
        assertEquals("Lyon", StationNameCleaner.cleanCityName("Estación de tren Lyon Part Dieu"))
        assertEquals("Praha", StationNameCleaner.cleanCityName("Praha hl.n."))
        assertEquals("Rome", StationNameCleaner.cleanCityName("Rome Termini"))
        assertEquals("Amsterdam", StationNameCleaner.cleanCityName("Amsterdam Centraal"))
    }

    @Test
    fun resolveBestCityKey_mapsCuratedAndRawCitiesAccurately() {
        assertEquals("Alicante", CityImageProvider.resolveBestCityKey("Alicante-termino"))
        assertEquals("Stockholm", CityImageProvider.resolveBestCityKey("Stockholm C"))
        assertEquals("Paris", CityImageProvider.resolveBestCityKey("Paris Gare de Lyon", "Summer EuroTrip"))
        assertEquals("München", CityImageProvider.resolveBestCityKey("München Hbf", "Bavaria Tour"))
        assertEquals("Bruxelles", CityImageProvider.resolveBestCityKey("Bruxelles-Midi"))
        assertEquals("Istanbul", CityImageProvider.resolveBestCityKey("I\u0307stanbul (Halkali)"))
        assertEquals("Amsterdam", CityImageProvider.resolveBestCityKey("Amsterdam Bijlmer"))
        assertEquals("Sofia", CityImageProvider.resolveBestCityKey("Sofia Central"))
        assertEquals("Cologne", CityImageProvider.resolveBestCityKey("Cologne Hbf"))
    }
}