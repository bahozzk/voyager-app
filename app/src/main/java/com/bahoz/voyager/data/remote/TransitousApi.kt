package com.bahoz.voyager.data.remote

import com.bahoz.voyager.data.remote.dto.MatchDto
import com.bahoz.voyager.data.remote.dto.PlanResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface TransitousApi {

    @GET("api/v1/geocode")
    suspend fun geocode(
        @Query("text") query: String,
        @Query("type") type: String = "STOP",
        @Query("mode") modes: String? = null
    ): List<MatchDto>

    @GET("api/v6/plan")
    suspend fun plan(
        @Query("fromPlace") from: String,
        @Query("toPlace") to: String,
        @Query("time") time: String? = null,
        @Query("date") date: String? = null,
        @Query("transitModes") transitModes: String? = null
    ): PlanResponseDto

    companion object {
        const val BASE_URL = "https://api.transitous.org/"
    }
}
