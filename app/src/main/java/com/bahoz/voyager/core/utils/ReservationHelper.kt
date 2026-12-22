package com.bahoz.voyager.core.utils

import java.util.Locale

data class ReservationPricing(
    val status: ReservationStatus,
    val secondClassCost: String,
    val firstClassCost: String,
    val badgeText: String,
    val description: String
)

enum class ReservationStatus {
    REQUIRED,
    RECOMMENDED,
    OPTIONAL,
    NOT_REQUIRED
}

object ReservationHelper {
    fun getReservationPricing(mode: String, lineName: String?, tripShortName: String? = null): ReservationPricing {
        val upperIdentifier = "${mode.uppercase(Locale.ROOT)} ${lineName?.uppercase(Locale.ROOT) ?: ""} ${tripShortName?.uppercase(Locale.ROOT) ?: ""}"

        return when {
            // Eurostar / Thalys
            upperIdentifier.contains("EUROSTAR") || upperIdentifier.contains("THALYS") -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€30",
                    firstClassCost = "€38",
                    badgeText = "Seat Reservation Required",
                    description = ""
                )
            }
            // TGV & TGV INOUI / Lyria
            upperIdentifier.contains("TGV") || upperIdentifier.contains("INOUI") || upperIdentifier.contains("LYRIA") || upperIdentifier.contains("OUIGO") -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€10 – €20",
                    firstClassCost = "€10 – €20",
                    badgeText = "Seat Reservation Required",
                    description = ""
                )
            }
            // Renfe AVE / Alvia / Avant / Euromed
            upperIdentifier.contains("AVE") || upperIdentifier.contains("ALVIA") || upperIdentifier.contains("EUROMED") || upperIdentifier.contains("AVANT") -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€10",
                    firstClassCost = "€13",
                    badgeText = "Seat Reservation Required",
                    description = ""
                )
            }
            // Trenitalia Frecciarossa / Frecciargento / Italo
            upperIdentifier.contains("FRECCIA") || upperIdentifier.contains("ITALO") -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€13",
                    firstClassCost = "€13",
                    badgeText = "Seat Reservation Required",
                    description = ""
                )
            }
            // Nightjet & Night trains
            upperIdentifier.contains("NIGHTJET") || upperIdentifier.contains("NJ") || upperIdentifier.contains("NIGHT") || upperIdentifier.contains("EURONIGHT") || upperIdentifier.contains("EN ") -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€14 (Seat) / €34 (Couchette)",
                    firstClassCost = "€75 (Sleeper)",
                    badgeText = "Night Train Reservation Required",
                    description = ""
                )
            }
            // Deutsche Bahn ICE / Railjet / EuroCity
            upperIdentifier.contains("ICE") || upperIdentifier.contains("RAILJET") || upperIdentifier.contains("RJ") || upperIdentifier.contains("RJX") || upperIdentifier.contains("EC ") || upperIdentifier.contains("EUROCITY") -> {
                ReservationPricing(
                    status = ReservationStatus.RECOMMENDED,
                    secondClassCost = "€4.90",
                    firstClassCost = "€5.90",
                    badgeText = "Reservation Recommended",
                    description = ""
                )
            }
            // Generic High-Speed
            mode.equals("HIGHSPEED_RAIL", ignoreCase = true) -> {
                ReservationPricing(
                    status = ReservationStatus.REQUIRED,
                    secondClassCost = "€10 – €15",
                    firstClassCost = "€13 – €20",
                    badgeText = "Seat Reservation Required",
                    description = ""
                )
            }
            // Regional / S-Bahn / Local
            mode.equals("REGIONAL_RAIL", ignoreCase = true) || mode.equals("SUBURBAN_RAIL", ignoreCase = true) || upperIdentifier.contains("TER") || upperIdentifier.contains("RE ") || upperIdentifier.contains("RB ") || upperIdentifier.contains("S-BAHN") || upperIdentifier.contains("CERCANIAS") -> {
                ReservationPricing(
                    status = ReservationStatus.NOT_REQUIRED,
                    secondClassCost = "Free",
                    firstClassCost = "Free",
                    badgeText = "No Reservation Needed",
                    description = ""
                )
            }
            // Bus / Coach
            mode.equals("BUS", ignoreCase = true) || mode.equals("COACH", ignoreCase = true) || mode.equals("LONG_DISTANCE_BUS", ignoreCase = true) || upperIdentifier.contains("BUS") || upperIdentifier.contains("COACH") || upperIdentifier.contains("FLIXBUS") -> {
                ReservationPricing(
                    status = ReservationStatus.NOT_REQUIRED,
                    secondClassCost = "",
                    firstClassCost = "",
                    badgeText = "",
                    description = ""
                )
            }
            else -> {
                ReservationPricing(
                    status = ReservationStatus.OPTIONAL,
                    secondClassCost = "€3",
                    firstClassCost = "€5",
                    badgeText = "Reservation Optional",
                    description = ""
                )
            }
        }
    }
}
