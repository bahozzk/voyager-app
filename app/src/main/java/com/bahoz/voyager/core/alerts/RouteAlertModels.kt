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
    val availableAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val targetDate: LocalDate get() = LocalDate.parse(targetDateIso)
    val targetTime: LocalTime get() = LocalTime.parse(targetTimeIso)
    val targetDateTime: LocalDateTime get() = LocalDateTime.of(targetDate, targetTime)
    val notificationId: Int get() = routeKey.hashCode() and 0x7FFFFFFF
    val isAvailable: Boolean get() = availableAtMillis != null
    val routeKey: String get() = buildRouteKey(fromStationId, fromLat, fromLon, toStationId, toLat, toLon)

    fun isExpired(nowMillis: Long = System.currentTimeMillis(), today: LocalDate = LocalDate.now()): Boolean {
        val availAt = availableAtMillis
        return if (availAt != null) (nowMillis - availAt) >= THREE_DAYS_MS else targetDate.isBefore(today)
    }

    fun openDateTime(): LocalDateTime {
        val ov = openTimeOverrideIso?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        return LocalDateTime.of(targetDate, ov ?: targetTime)
    }

    companion object {
        private const val THREE_DAYS_MS = 3L * 24L * 60L * 60L * 1000L
        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

        fun buildRouteKey(fId: String, fLat: Double, fLon: Double, tId: String, tLat: Double, tLon: Double): String {
            val fk = fId.ifBlank { "%.4f,%.4f".format(Locale.US, fLat, fLon) }
            val tk = tId.ifBlank { "%.4f,%.4f".format(Locale.US, tLat, tLon) }
            return "$fk|$tk"
        }

        fun buildRouteId(from: Station, to: Station): String =
            buildRouteKey(from.id, from.latitude, from.longitude, to.id, to.latitude, to.longitude)

        fun create(from: Station, to: Station, dt: LocalDateTime): RouteAlert = RouteAlert(
            id = buildRouteId(from, to),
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
