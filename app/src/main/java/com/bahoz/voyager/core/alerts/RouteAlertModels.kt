package com.bahoz.voyager.core.alerts

import com.bahoz.voyager.domain.models.Station
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RouteAlert(
    val id: String,
    val fromStationId: String,
    val fromStationName: String,
    val fromLat: Double,
    val fromLon: Double,
    val toStationId: String,
    val toStationName: String,
    val toLat: Double,
    val toLon: Double,
    val targetDateIso: String,
    val targetTimeIso: String,
    val openTimeOverrideIso: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val targetDate: LocalDate get() = LocalDate.parse(targetDateIso)
    val targetTime: LocalTime get() = LocalTime.parse(targetTimeIso)
    val targetDateTime: LocalDateTime get() = LocalDateTime.of(targetDate, targetTime)
    val notificationId: Int get() = id.hashCode() and 0x7FFFFFFF

    fun openDateTime(): LocalDateTime {
        val ov = openTimeOverrideIso?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        return LocalDateTime.of(targetDate, ov ?: targetTime)
    }

    companion object {
        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

        fun buildId(from: Station, to: Station, date: LocalDate): String {
            val fk = from.id.ifBlank { "%.4f,%.4f".format(Locale.US, from.latitude, from.longitude) }
            val tk = to.id.ifBlank { "%.4f,%.4f".format(Locale.US, to.latitude, to.longitude) }
            return "$fk|$tk|$date"
        }

        fun create(from: Station, to: Station, dt: LocalDateTime): RouteAlert = RouteAlert(
            id = buildId(from, to, dt.toLocalDate()),
            fromStationId = from.id, fromStationName = from.name, fromLat = from.latitude, fromLon = from.longitude,
            toStationId = to.id, toStationName = to.name, toLat = to.latitude, toLon = to.longitude,
            targetDateIso = dt.toLocalDate().toString(),
            targetTimeIso = dt.toLocalTime().format(TIME_FMT)
        )
    }
}

sealed interface RouteAvailabilityCheckState {
    object Idle : RouteAvailabilityCheckState
    object Checking : RouteAvailabilityCheckState
    object Available : RouteAvailabilityCheckState
    object Unconfirmed : RouteAvailabilityCheckState
}
