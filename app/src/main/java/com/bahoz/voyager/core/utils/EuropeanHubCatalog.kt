package com.bahoz.voyager.core.utils

import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode

data class EuropeanHub(
    val city: String,
    val flag: String,
    val trainStation: Station,
    val busStation: Station
)

object EuropeanHubCatalog {

    val HUBS: List<EuropeanHub> = listOf(
        EuropeanHub(
            city = "Paris",
            flag = "🇫🇷",
            trainStation = Station(
                id = "fr-sncf_FR:SNCF:87686006",
                name = "Paris Gare de Lyon",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8443,
                longitude = 2.3730,
                importance = 100.0,
                subtitleLocation = "Paris, FR"
            ),
            busStation = Station(
                id = "dcbb1bbd-9603-11e6-9066-549f350fcb0c",
                name = "Paris (Bercy Seine)",
                cityName = "Paris",
                countryCode = "FR",
                latitude = 48.8353,
                longitude = 2.3805,
                importance = 100.0,
                subtitleLocation = "Paris, FR"
            )
        ),
        EuropeanHub(
            city = "Amsterdam",
            flag = "🇳🇱",
            trainStation = Station(
                id = "nl-ns_NL:NS:8400058",
                name = "Amsterdam Centraal",
                cityName = "Amsterdam",
                countryCode = "NL",
                latitude = 52.3791,
                longitude = 4.9003,
                importance = 100.0,
                subtitleLocation = "Amsterdam, NL"
            ),
            busStation = Station(
                id = "dcbaa0d9-9603-11e6-9066-549f350fcb0c",
                name = "Amsterdam Sloterdijk",
                cityName = "Amsterdam",
                countryCode = "NL",
                latitude = 52.3888,
                longitude = 4.8378,
                importance = 100.0,
                subtitleLocation = "Amsterdam, NL"
            )
        ),
        EuropeanHub(
            city = "Berlin",
            flag = "🇩🇪",
            trainStation = Station(
                id = "de-db_DE:DB:8011160",
                name = "Berlin Hbf",
                cityName = "Berlin",
                countryCode = "DE",
                latitude = 52.5255,
                longitude = 13.3695,
                importance = 100.0,
                subtitleLocation = "Berlin, DE"
            ),
            busStation = Station(
                id = "dcbaa1b9-9603-11e6-9066-549f350fcb0c",
                name = "Berlin Central Bus Station (ZOB)",
                cityName = "Berlin",
                countryCode = "DE",
                latitude = 52.5073,
                longitude = 13.2794,
                importance = 100.0,
                subtitleLocation = "Berlin, DE"
            )
        ),
        EuropeanHub(
            city = "Vienna",
            flag = "🇦🇹",
            trainStation = Station(
                id = "at-oebb_AT:OEBB:8103000",
                name = "Wien Hbf",
                cityName = "Vienna",
                countryCode = "AT",
                latitude = 48.1851,
                longitude = 16.3764,
                importance = 100.0,
                subtitleLocation = "Vienna, AT"
            ),
            busStation = Station(
                id = "dcbab4de-9603-11e6-9066-549f350fcb0c",
                name = "Vienna (Erdberg VIB)",
                cityName = "Vienna",
                countryCode = "AT",
                latitude = 48.1912,
                longitude = 16.4137,
                importance = 100.0,
                subtitleLocation = "Vienna, AT"
            )
        ),
        EuropeanHub(
            city = "Rome",
            flag = "🇮🇹",
            trainStation = Station(
                id = "it-rfi_IT:RFI:830008409",
                name = "Roma Termini",
                cityName = "Rome",
                countryCode = "IT",
                latitude = 41.9014,
                longitude = 12.5018,
                importance = 100.0,
                subtitleLocation = "Rome, IT"
            ),
            busStation = Station(
                id = "dcbb95f5-9603-11e6-9066-549f350fcb0c",
                name = "Rome (Tiburtina)",
                cityName = "Rome",
                countryCode = "IT",
                latitude = 41.9098,
                longitude = 12.5288,
                importance = 100.0,
                subtitleLocation = "Rome, IT"
            )
        ),
        EuropeanHub(
            city = "Prague",
            flag = "🇨🇿",
            trainStation = Station(
                id = "cz-szdc_CZ:SZDC:5457076",
                name = "Praha hl.n.",
                cityName = "Prague",
                countryCode = "CZ",
                latitude = 50.0831,
                longitude = 14.4356,
                importance = 100.0,
                subtitleLocation = "Prague, CZ"
            ),
            busStation = Station(
                id = "dcbb6632-9603-11e6-9066-549f350fcb0c",
                name = "Prague (Florenc)",
                cityName = "Prague",
                countryCode = "CZ",
                latitude = 50.0894,
                longitude = 14.4402,
                importance = 100.0,
                subtitleLocation = "Prague, CZ"
            )
        ),
        EuropeanHub(
            city = "Barcelona",
            flag = "🇪🇸",
            trainStation = Station(
                id = "es-adif_ES:ADIF:71801",
                name = "Barcelona-Sants",
                cityName = "Barcelona",
                countryCode = "ES",
                latitude = 41.3790,
                longitude = 2.1402,
                importance = 100.0,
                subtitleLocation = "Barcelona, ES"
            ),
            busStation = Station(
                id = "dcbac893-9603-11e6-9066-549f350fcb0c",
                name = "Barcelona (Nord)",
                cityName = "Barcelona",
                countryCode = "ES",
                latitude = 41.3942,
                longitude = 2.1834,
                importance = 100.0,
                subtitleLocation = "Barcelona, ES"
            )
        ),
        EuropeanHub(
            city = "Zurich",
            flag = "🇨🇭",
            trainStation = Station(
                id = "ch-sbb_CH:SBB:8503000",
                name = "Zürich HB",
                cityName = "Zurich",
                countryCode = "CH",
                latitude = 47.3782,
                longitude = 8.5402,
                importance = 100.0,
                subtitleLocation = "Zurich, CH"
            ),
            busStation = Station(
                id = "dcbb6bfe-9603-11e6-9066-549f350fcb0c",
                name = "Zurich (Carpark Sihlquai)",
                cityName = "Zurich",
                countryCode = "CH",
                latitude = 47.3820,
                longitude = 8.5366,
                importance = 100.0,
                subtitleLocation = "Zurich, CH"
            )
        ),
        EuropeanHub(
            city = "Brussels",
            flag = "🇧🇪",
            trainStation = Station(
                id = "be-sncb_BE:SNCB:8814001",
                name = "Bruxelles-Midi",
                cityName = "Brussels",
                countryCode = "BE",
                latitude = 50.8357,
                longitude = 4.3365,
                importance = 100.0,
                subtitleLocation = "Brussels, BE"
            ),
            busStation = Station(
                id = "dcbae9ae-9603-11e6-9066-549f350fcb0c",
                name = "Brussels (South Station)",
                cityName = "Brussels",
                countryCode = "BE",
                latitude = 50.8352,
                longitude = 4.3347,
                importance = 100.0,
                subtitleLocation = "Brussels, BE"
            )
        )
    )

    fun getStation(city: String, transitMode: TransitMode): Station {
        val hub = HUBS.firstOrNull { it.city.equals(city, ignoreCase = true) } ?: HUBS.first()
        return if (transitMode == TransitMode.BUS) hub.busStation else hub.trainStation
    }
}
