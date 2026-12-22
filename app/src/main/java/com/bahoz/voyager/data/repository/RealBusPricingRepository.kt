package com.bahoz.voyager.data.repository

import com.bahoz.voyager.core.utils.FlixbusSanitizer
import com.bahoz.voyager.data.remote.FlixbusApiService
import com.bahoz.voyager.domain.repository.BusPricingRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealBusPricingRepository @Inject constructor(
    private val flixbusApi: FlixbusApiService
) : BusPricingRepository {

    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    override suspend fun getBusPrice(
        fromCity: String,
        toCity: String,
        date: LocalDate
    ): Result<Double> {
        return runCatching {
            val cleanFrom = FlixbusSanitizer.sanitizeCityNameForFlixbus(fromCity)
            val cleanTo = FlixbusSanitizer.sanitizeCityNameForFlixbus(toCity)

            // Step 1: Autocomplete fromCity ID
            val fromCities = flixbusApi.autocompleteCities(query = cleanFrom, lang = "en")
            val fromCityId = fromCities.firstOrNull { !it.id.isNullOrBlank() }?.id
                ?: throw NoSuchElementException("No Flixbus city found for: $cleanFrom")

            // Step 2: Autocomplete toCity ID
            val toCities = flixbusApi.autocompleteCities(query = cleanTo, lang = "en")
            val toCityId = toCities.firstOrNull { !it.id.isNullOrBlank() }?.id
                ?: throw NoSuchElementException("No Flixbus city found for: $cleanTo")

            // Step 3: Format departure date strictly as dd.MM.yyyy
            val formattedDate = date.format(dateFormatter)

            // Step 4: Search trips & pricing
            val searchResponse = flixbusApi.searchTrips(
                fromCityId = fromCityId,
                toCityId = toCityId,
                departureDate = formattedDate
            )

            // Step 5: Iterate through all trips -> results map -> available items -> min price.total
            val availablePrices = searchResponse.trips
                ?.flatMap { trip -> trip.results?.values.orEmpty() }
                ?.filter { it.status.equals("available", ignoreCase = true) }
                ?.mapNotNull { it.price?.total }
                ?.filter { it > 0.0 }
                ?: emptyList()

            val minPrice = availablePrices.minOrNull()
                ?: throw NoSuchElementException("No available priced trips found between $fromCity and $toCity for $formattedDate")

            minPrice
        }
    }
}
