package com.bahoz.voyager.data.remote

import com.bahoz.voyager.data.remote.dto.ItabusStationsResponseDto
import com.bahoz.voyager.data.remote.dto.ItabusTravelsResponseDto
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

interface ItabusApiService {

    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Accept: application/json"
    )
    @GET("on/demandware.store/Sites-ITABUS-Site/it/Api-Stations")
    suspend fun getStations(): ItabusStationsResponseDto

    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Accept: application/json"
    )
    @GET("on/demandware.store/Sites-ITABUS-Site/it/Api-Travels")
    suspend fun searchTravels(
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("datestart") dateStart: String,
        @Query("adults") adults: Int = 1,
        @Query("children") children: Int = 0
    ): ItabusTravelsResponseDto
}
