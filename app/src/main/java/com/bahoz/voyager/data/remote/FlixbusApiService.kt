package com.bahoz.voyager.data.remote

import com.bahoz.voyager.data.remote.dto.FlixCityDto
import com.bahoz.voyager.data.remote.dto.FlixbusSearchResponse
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

interface FlixbusApiService {

    companion object {
        const val BASE_URL = "https://global.api.flixbus.com/"
    }

    /**
     * City ID Lookup:
     * GET https://global.api.flixbus.com/search/autocomplete/cities?q=Grenoble&lang=en
     */
    @Headers("User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
    @GET("search/autocomplete/cities")
    suspend fun autocompleteCities(
        @Query("q") query: String,
        @Query("lang") lang: String = "en"
    ): List<FlixCityDto>

    /**
     * Station ID & Address Lookup:
     * GET https://global.api.flixbus.com/search/autocomplete/stations?q=Grenoble&lang=fr
     */
    @Headers("User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
    @GET("search/autocomplete/stations")
    suspend fun autocompleteStations(
        @Query("q") query: String,
        @Query("lang") lang: String = "fr"
    ): List<com.bahoz.voyager.data.remote.dto.FlixStationAutocompleteDto>

    /**
     * Search & Pricing:
     * GET https://global.api.flixbus.com/search/service/v4/search?from_city_id=...&to_city_id=...&departure_date=25.08.2026&products={"adult":1}&currency=EUR&locale=en&search_by=cities
     */
    @Headers("User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
    @GET("search/service/v4/search")
    suspend fun searchTrips(
        @Query("from_city_id") fromCityId: String,
        @Query("to_city_id") toCityId: String,
        @Query("departure_date") departureDate: String, // dd.MM.yyyy
        @Query("products") products: String = "{\"adult\":1}",
        @Query("currency") currency: String = "EUR",
        @Query("locale") locale: String = "fr",
        @Query("search_by") searchBy: String = "cities",
        @Query("include_after_midnight_rides") includeAfterMidnightRides: Int = 1,
        @Query("disable_distribusion_trips") disableDistribusionTrips: Int = 0,
        @Query("disable_global_trips") disableGlobalTrips: Int = 0,
        @Query("disable_trips") disableTrips: String = "[]"
    ): FlixbusSearchResponse

    /**
     * Trip Details & Intermediate Stops:
     * GET https://global.api.flixbus.com/search/service/v2/trip/details?locale=fr&trip=...
     */
    @Headers("User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
    @GET("search/service/v2/trip/details")
    suspend fun getTripDetails(
        @Query("trip") tripUid: String,
        @Query("locale") locale: String = "fr"
    ): com.bahoz.voyager.data.remote.dto.FlixbusTripDetailsResponse
}
