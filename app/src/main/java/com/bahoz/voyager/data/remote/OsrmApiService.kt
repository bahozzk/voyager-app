package com.bahoz.voyager.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

interface OsrmApiService {

    companion object {
        const val BASE_URL = "https://router.project-osrm.org/"
    }

    /**
     * OSRM European Highway / Road Driving Route:
     * GET https://router.project-osrm.org/route/v1/driving/5.7139,45.1928;7.6577,45.0701?overview=full&geometries=polyline6
     */
    @Headers("User-Agent: Voyager-App/1.0 (Android; DiscoverEU Trip Planner)")
    @GET("route/v1/driving/{coordinates}")
    suspend fun getDrivingRoute(
        @Path(value = "coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "polyline6"
    ): OsrmRouteResponse
}

data class OsrmRouteResponse(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("routes")
    val routes: List<OsrmRouteItem>? = null
)

data class OsrmRouteItem(
    @SerializedName("geometry")
    val geometry: String? = null,
    @SerializedName("distance")
    val distance: Double? = null,
    @SerializedName("duration")
    val duration: Double? = null
)
