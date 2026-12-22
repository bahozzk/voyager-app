package com.bahoz.voyager

import com.bahoz.voyager.core.utils.RailwayNameFormatter
import com.bahoz.voyager.core.utils.StationNameFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class StationNameFormatterTest {

    @Test
    fun format_rawGtfsWithTrailingArtifacts_cleansProperly() {
        assertEquals("Paris Gare du Nord", RailwayNameFormatter.format("PARIS NORD, -"))
        assertEquals("Berlin Hbf", RailwayNameFormatter.format("BERLIN HBF"))
        assertEquals("Amsterdam Centraal", RailwayNameFormatter.format("AMSTERDAM CENTRAAL, "))
    }

    @Test
    fun format_allCapsName_transformsToTitleCase() {
        assertEquals("Frankfurt (Main) Hbf", RailwayNameFormatter.format("FRANKFURT(MAIN)HBF"))
        assertEquals("Lyon Part Dieu", RailwayNameFormatter.format("LYON PART DIEU"))
        assertEquals("Gare de Lyon", RailwayNameFormatter.format("GARE DE LYON"))
    }

    @Test
    fun format_stationWithCode_cleansCode() {
        assertEquals("München Hbf", RailwayNameFormatter.format("MÜNCHEN HBF (8000261)"))
    }

    @Test
    fun format_foreignPrefixesAndAestheticHbf_cleansProperly() {
        assertEquals("Lyon Part Dieu", RailwayNameFormatter.format("Estación de tren Lyon Part Dieu"))
        assertEquals("Barcelona-Sants", RailwayNameFormatter.format("Estación de tren Barcelona-Sants"))
        assertEquals("Wien Hbf", RailwayNameFormatter.format("Wien Hauptbahnhof"))
        assertEquals("Praha hl.n.", RailwayNameFormatter.format("Praha hl. n."))
    }

    @Test
    fun format_hyphenAndSlashSeparatedWords_casedProperly() {
        assertEquals("Chambéry - Challes-les-Eaux", RailwayNameFormatter.format("CHAMBÉRY - CHALLES-LES-EAUX"))
        assertEquals("Alicante/Alacant-Terminal", RailwayNameFormatter.format("ALICANTE/ALACANT-TERMINAL"))
        assertEquals("Valence TGV Rhône-Alpes Sud", RailwayNameFormatter.format("VALENCE TGV RHÔNE-ALPES SUD"))
    }

    @Test
    fun format_preservesRailwayAcronymsAndParticles() {
        assertEquals("Paris Gare de l'Est", RailwayNameFormatter.format("PARIS GARE DE L'EST"))
        assertEquals("Frankfurt am Main Hbf", RailwayNameFormatter.format("FRANKFURT AM MAIN HBF"))
        assertEquals("Aéroport Charles de Gaulle 2 TGV", RailwayNameFormatter.format("AÉROPORT CHARLES DE GAULLE 2 TGV"))
        assertEquals("La Spezia Centrale", RailwayNameFormatter.format("LA SPEZIA CENTRALE"))
    }
}
