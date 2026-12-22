package com.bahoz.voyager.data.remote

import com.bahoz.voyager.data.remote.dto.RegioJetCountryDto
import com.bahoz.voyager.data.remote.dto.RegioJetRouteDetailDto
import com.bahoz.voyager.data.remote.dto.RegioJetSearchResponseDto
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

interface RegioJetApiService {

    companion object {
        const val BASE_URL = "https://brn-ybus-pubapi.sa.cz/"
    }

    /**
     * Complete Locations Dictionary:
     * GET https://brn-ybus-pubapi.sa.cz/restapi/consts/locations
     */
    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Accept: application/json",
        "x-currency: EUR",
        "x-lang: en"
    )
    @GET("restapi/consts/locations")
    suspend fun getLocations(): List<RegioJetCountryDto>

    /**
     * Search Routes:
     * GET https://brn-ybus-pubapi.sa.cz/restapi/routes/search/simple?tariffs=REGULAR&toLocationType=CITY&fromLocationType=CITY&fromLocationId=10202003&toLocationId=10202072&departureDate=2026-08-26
     */
    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Accept: application/json",
        "x-currency: EUR",
        "x-lang: en"
    )
    @GET("restapi/routes/search/simple")
    suspend fun searchRoutes(
        @Query("fromLocationId") fromLocationId: Long,
        @Query("toLocationId") toLocationId: Long,
        @Query("departureDate") departureDate: String, // yyyy-MM-dd
        @Query("fromLocationType") fromLocationType: String = "CITY",
        @Query("toLocationType") toLocationType: String = "CITY",
        @Query("tariffs") tariffs: String = "REGULAR"
    ): RegioJetSearchResponseDto

    /**
     * Route Detail & Sections / Transfers:
     * GET https://brn-ybus-pubapi.sa.cz/restapi/routes/{routeId}/simple?fromStationId=10204003&toStationId=10204076&tariffs=REGULAR
     */
    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Accept: application/json",
        "x-currency: EUR",
        "x-lang: en"
    )
    @GET("restapi/routes/{routeId}/simple")
    suspend fun getRouteDetails(
        @Path("routeId") routeId: String,
        @Query("fromStationId") fromStationId: Long,
        @Query("toStationId") toStationId: Long,
        @Query("tariffs") tariffs: String = "REGULAR"
    ): RegioJetRouteDetailDto
}
