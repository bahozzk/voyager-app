package com.bahoz.voyager

import com.bahoz.voyager.core.utils.CountryCodeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryCodeHelperTest {

    @Test
    fun normalize_convertsIso3ToIso2() {
        assertEquals("FR", CountryCodeHelper.normalize("FRA"))
        assertEquals("ES", CountryCodeHelper.normalize("ESP"))
        assertEquals("DE", CountryCodeHelper.normalize("DEU"))
        assertEquals("IT", CountryCodeHelper.normalize("ITA"))
        assertEquals("AT", CountryCodeHelper.normalize("AUT"))
        assertEquals("CZ", CountryCodeHelper.normalize("CZE"))
        assertEquals("NL", CountryCodeHelper.normalize("NLD"))
        assertEquals("CH", CountryCodeHelper.normalize("CHE"))
    }

    @Test
    fun normalize_handlesLowercaseAndNames() {
        assertEquals("FR", CountryCodeHelper.normalize("fr"))
        assertEquals("FR", CountryCodeHelper.normalize("France"))
        assertEquals("DE", CountryCodeHelper.normalize("de"))
        assertEquals("DE", CountryCodeHelper.normalize("Germany"))
    }

    @Test
    fun isInterrailCountry_rejectsNonEuropeanCountries() {
        // USA and Canada stops (e.g. Chamberlain SK CA, Burley ID US)
        assertFalse(CountryCodeHelper.isInterrailCountry("US"))
        assertFalse(CountryCodeHelper.isInterrailCountry("USA"))
        assertFalse(CountryCodeHelper.isInterrailCountry("CA"))
        assertFalse(CountryCodeHelper.isInterrailCountry("CAN"))
        assertFalse(CountryCodeHelper.isInterrailCountry("AU"))
        assertFalse(CountryCodeHelper.isInterrailCountry("CN"))
        assertFalse(CountryCodeHelper.isInterrailCountry(null))
        assertFalse(CountryCodeHelper.isInterrailCountry(""))
    }

    @Test
    fun isInterrailCountry_acceptsAllMajorInterrailCountries() {
        assertTrue(CountryCodeHelper.isInterrailCountry("FR"))
        assertTrue(CountryCodeHelper.isInterrailCountry("FRA"))
        assertTrue(CountryCodeHelper.isInterrailCountry("DE"))
        assertTrue(CountryCodeHelper.isInterrailCountry("DEU"))
        assertTrue(CountryCodeHelper.isInterrailCountry("ES"))
        assertTrue(CountryCodeHelper.isInterrailCountry("ESP"))
        assertTrue(CountryCodeHelper.isInterrailCountry("IT"))
        assertTrue(CountryCodeHelper.isInterrailCountry("ITA"))
        assertTrue(CountryCodeHelper.isInterrailCountry("AT"))
        assertTrue(CountryCodeHelper.isInterrailCountry("CZ"))
        assertTrue(CountryCodeHelper.isInterrailCountry("NL"))
        assertTrue(CountryCodeHelper.isInterrailCountry("BE"))
        assertTrue(CountryCodeHelper.isInterrailCountry("CH"))
        assertTrue(CountryCodeHelper.isInterrailCountry("GB"))
        assertTrue(CountryCodeHelper.isInterrailCountry("PL"))
    }
}
