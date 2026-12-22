package com.bahoz.voyager

import com.bahoz.voyager.core.utils.TransportModeFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.TransitMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TransportModeFormatterTest {

    private fun createLeg(
        mode: String,
        lineName: String? = null,
        tripShortName: String? = null,
        from: String = "Origin",
        to: String = "Destination"
    ): Leg {
        return Leg(
            mode = mode,
            from = from,
            to = to,
            startTime = LocalDateTime.now(),
            endTime = LocalDateTime.now().plusHours(2),
            durationSeconds = 7200,
            lineName = lineName,
            tripShortName = tripShortName
        )
    }

    private fun createJourney(
        legs: List<Leg>,
        transportType: TransitMode = TransitMode.TRAIN
    ): Journey {
        return Journey(
            id = "test_journey_1",
            departureCity = "Origin",
            arrivalCity = "Destination",
            departureTime = LocalTime.of(5, 17),
            arrivalTime = LocalTime.of(8, 15),
            duration = "2h 58m",
            transportType = transportType,
            date = LocalDate.now(),
            legs = legs
        )
    }

    @Test
    fun formatTrainIdentity_combinesLineAndTripShortName() {
        // Spanish High-Speed train: AVE 05273
        val ave = TransportModeFormatter.formatTrainIdentity(
            mode = "HIGHSPEED_RAIL",
            lineName = "AVE",
            tripShortName = "05273"
        )
        assertEquals("AVE 05273", ave)

        // French High-Speed train: TGV 6612
        val tgv = TransportModeFormatter.formatTrainIdentity(
            mode = "HIGHSPEED_RAIL",
            lineName = "TGV",
            tripShortName = "6612"
        )
        assertEquals("TGV 6612", tgv)

        // When line name already contains train number
        val ice = TransportModeFormatter.formatTrainIdentity(
            mode = "HIGHSPEED_RAIL",
            lineName = "ICE 123",
            tripShortName = "123"
        )
        assertEquals("ICE 123", ice)

        // Regional train with number only
        val regionalNumberOnly = TransportModeFormatter.formatTrainIdentity(
            mode = "REGIONAL_RAIL",
            lineName = null,
            tripShortName = "17510"
        )
        assertEquals("Regional Train 17510", regionalNumberOnly)

        // Regional train with line only
        val terOnly = TransportModeFormatter.formatTrainIdentity(
            mode = "REGIONAL_RAIL",
            lineName = "TER",
            tripShortName = null
        )
        assertEquals("TER", terOnly)
    }

    @Test
    fun isTransitLeg_filtersOutWalkingAndFootpaths() {
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("WALK")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("walking")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("FOOTPATH")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("TRANSFER")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("STATION_TRANSFER")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("BICYCLE")))
        assertFalse(TransportModeFormatter.isTransitLeg(createLeg("CAR")))

        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("RAIL")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("HIGHSPEED_RAIL")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("REGIONAL_RAIL")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("SUBURBAN_RAIL")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("SUBURBAN")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("BUS")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("COACH")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("TRAM")))
        assertTrue(TransportModeFormatter.isTransitLeg(createLeg("METRO")))
    }

    @Test
    fun formatJourneyIdentity_filtersOutWalkLegAndDisplaysTrainNumber() {
        // User scenario: Walk from Alicante - Luceros to Alicante-Terminal + Train AVE 05273 to Madrid
        val journey = createJourney(
            legs = listOf(
                createLeg(mode = "WALK", from = "Alicante - Luceros", to = "Alicante-Terminal"),
                createLeg(mode = "HIGHSPEED_RAIL", lineName = "AVE", tripShortName = "05273", from = "Alicante-Terminal", to = "Madrid-Atocha")
            )
        )

        val identity = TransportModeFormatter.formatJourneyIdentity(journey)
        assertEquals("AVE 05273", identity)
    }

    @Test
    fun formatJourneyIdentity_selectsPrimaryFlagshipTrainForMultiLegJourney() {
        // Multi-leg journey: Walk + AVE 05273 + Walk + Cercanías C-3
        val multiLegJourney = createJourney(
            legs = listOf(
                createLeg(mode = "WALK", from = "Alicante - Luceros", to = "Alicante-Terminal"),
                createLeg(mode = "HIGHSPEED_RAIL", lineName = "AVE", tripShortName = "05273", from = "Alicante-Terminal", to = "Madrid-Chamartín"),
                createLeg(mode = "FOOTPATH", from = "Madrid-Chamartín", to = "Madrid-Chamartín Cercanías"),
                createLeg(mode = "SUBURBAN_RAIL", lineName = "Cercanías", tripShortName = "C-3", from = "Madrid-Chamartín Cercanías", to = "Madrid-Atocha Cercanías")
            )
        )

        // Must display the clean primary train "AVE 05273" without ugly chaining!
        val identity = TransportModeFormatter.formatJourneyIdentity(multiLegJourney)
        assertEquals("AVE 05273", identity)
    }

    @Test
    fun formatJourneyIdentity_handlesPureWalkJourney() {
        val pureWalkJourney = createJourney(
            legs = listOf(
                createLeg(mode = "WALK", from = "A", to = "B")
            )
        )

        val identity = TransportModeFormatter.formatJourneyIdentity(pureWalkJourney)
        assertEquals("Walk", identity)
    }

    @Test
    fun formatJourneyIdentity_handlesEmptyLegs() {
        val emptyTrainJourney = createJourney(legs = emptyList(), transportType = TransitMode.TRAIN)
        assertEquals("Train", TransportModeFormatter.formatJourneyIdentity(emptyTrainJourney))

        val emptyBusJourney = createJourney(legs = emptyList(), transportType = TransitMode.BUS)
        assertEquals("Bus", TransportModeFormatter.formatJourneyIdentity(emptyBusJourney))
    }
}
