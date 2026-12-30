package com.bahoz.voyager.domain.models

data class Station(
    val id: String,
    val name: String,
    val cityName: String? = null,
    val cityId: String? = null,
    val countryCode: String? = null,
    val latitude: Double,
    val longitude: Double,
    val importance: Double = 0.0,
    val isCityGroupHeader: Boolean = false,
    val isChildStation: Boolean = false,
    val subtitleLocation: String? = null,
    val alternativeNames: List<String> = emptyList(),
    val isAirport: Boolean = false
) {
    val country: String?
        get() = countryCode
}
