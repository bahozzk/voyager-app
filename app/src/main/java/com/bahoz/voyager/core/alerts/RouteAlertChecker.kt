package com.bahoz.voyager.core.alerts

import com.bahoz.voyager.data.remote.TransitousApi
import com.bahoz.voyager.data.repository.TrainlineStationRepository
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteAlertChecker @Inject constructor(
    private val api: TransitousApi,
    private val trainlineStationRepo: TrainlineStationRepository
) {
    private val modes = "RAIL,HIGHSPEED_RAIL,LONG_DISTANCE,REGIONAL_RAIL,SUBURBAN"
    private val coordRegex = Regex("""^-?\d+(\.\d+)?,-?\d+(\.\d+)?$""")

    suspend fun hasTrainOnNearbyDates(
        fromStationId: String, fromLat: Double, fromLon: Double,
        toStationId: String, toLat: Double, toLon: Double,
        requestedDate: LocalDate, maxAvailableDate: LocalDate?
    ): Boolean {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val days = buildList {
            if (now.hour < 17 && today != requestedDate) add(today)
            val tomorrow = today.plusDays(1)
            if (tomorrow != requestedDate) add(tomorrow)
        }.filter { maxAvailableDate == null || !it.isAfter(maxAvailableDate) }
        return days.any {
            hasTrainsAt(fromStationId, fromLat, fromLon, toStationId, toLat, toLon, it, LocalTime.of(9, 0), null)
        }
    }

    suspend fun findAvailableOpenTimeForAlert(alert: RouteAlert): LocalTime? {
        if (hasTrainsAt(alert.fromStationId, alert.fromLat, alert.fromLon, alert.toStationId, alert.toLat, alert.toLon, alert.targetDate, alert.targetTime, alert.targetDateTime)) {
            return alert.targetTime
        }
        val morning = LocalTime.of(6, 0)
        if (alert.targetTime != morning && hasTrainsAt(alert.fromStationId, alert.fromLat, alert.fromLon, alert.toStationId, alert.toLat, alert.toLon, alert.targetDate, morning, null)) {
            return morning
        }
        return null
    }

    private suspend fun hasTrainsAt(
        fromId: String, fromLat: Double, fromLon: Double,
        toId: String, toLat: Double, toLon: Double,
        date: LocalDate, time: LocalTime, minStart: LocalDateTime?
    ): Boolean {
        val isMeta = trainlineStationRepo.isRootMetaStation(fromId)
        val rawDt = LocalDateTime.of(date, time)
        val qTime = "${(if (isMeta) rawDt.minusMinutes(25) else rawDt).withSecond(0).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
        val pFrom = resolvePlace(fromId, fromLat, fromLon)
        val pTo = resolvePlace(toId, toLat, toLon)
        val cFrom = if (fromLat != 0.0 || fromLon != 0.0) "$fromLat,$fromLon" else null
        val cTo = if (toLat != 0.0 || toLon != 0.0) "$toLat,$toLon" else null
        if (queryOk(pFrom, pTo, qTime, date, minStart)) return true
        return cFrom != null && cTo != null && (pFrom != cFrom || pTo != cTo) && queryOk(cFrom, cTo, qTime, date, minStart)
    }

    private suspend fun queryOk(from: String, to: String, time: String, expectedDate: LocalDate, minStart: LocalDateTime?): Boolean = try {
        api.plan(from = from, to = to, time = time, transitModes = modes).itineraries.any { it ->
            val hasRail = it.legs.any { l -> !l.mode.equals("WALK", true) && !l.mode.equals("BIKE", true) && !l.mode.equals("BICYCLE", true) && !l.mode.equals("CAR", true) }
            val start = it.legs.firstOrNull()?.startTime?.let { s -> runCatching { OffsetDateTime.parse(s) }.getOrNull() }
            hasRail && start != null && start.toLocalDate() == expectedDate && (minStart == null || !start.toLocalDateTime().isBefore(minStart))
        }
    } catch (ce: CancellationException) { throw ce } catch (_: Exception) { false }

    private fun resolvePlace(id: String, lat: Double, lon: Double): String {
        val hasC = lat != 0.0 || lon != 0.0
        return when {
            (id.startsWith("curated", true) || id.contains("_")) && hasC -> "$lat,$lon"
            id.contains(",") && coordRegex.matches(id) -> id
            hasC && (id.isBlank() || id.startsWith("curated", true)) -> "$lat,$lon"
            else -> id
        }
    }
}
