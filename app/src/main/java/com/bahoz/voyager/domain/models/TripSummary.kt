package com.bahoz.voyager.domain.models

import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.*

data class TripSummary(
    val origin: String, val destination: String, val dateRange: String,
    val totalDuration: String, val journeyCount: Int, val journeyCountLabel: String,
    val totalDays: Long = 1L, val travelStats: String = "0 Journeys · 0 Days",
    val hasJourneys: Boolean, val isRoundTrip: Boolean = false
)

fun Journey.durationMinutes(): Long {
    val h = Regex("(\\d+)\\s*h").find(duration)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val m = Regex("(\\d+)\\s*m").find(duration)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    return (h * 60L) + m
}

fun Journey.startDateTime(): LocalDateTime = LocalDateTime.of(date, departureTime)

fun Journey.arrivalDayOffset(): Int {
    val fl = legs.firstOrNull(); val ll = legs.lastOrNull()
    if (fl != null && ll != null && fl.startTime.toLocalDate() == date) {
        val d = ChronoUnit.DAYS.between(fl.startTime.toLocalDate(), ll.endTime.toLocalDate()).toInt()
        if (d in 0..7) return d
    }
    val mins = durationMinutes()
    if (mins > 0L) return ChronoUnit.DAYS.between(date, startDateTime().plusMinutes(mins).toLocalDate()).toInt().coerceAtLeast(0)
    return if (arrivalTime.isBefore(departureTime)) 1 else 0
}

fun Journey.arrivalDate(): LocalDate = date.plusDays(arrivalDayOffset().toLong())
fun List<Journey>.sortedChronologically(): List<Journey> = sortedWith(compareBy({ it.startDateTime() }, { it.savedAt }, { it.id }))
fun Trip.chronologicalJourneys(): List<Journey> = journeys.sortedChronologically()

private fun geoKm(la1: Double, lo1: Double, la2: Double, lo2: Double): Double {
    val dLa = Math.toRadians(la2 - la1); val dLo = Math.toRadians(lo2 - lo1)
    val a = sin(dLa / 2).pow(2) + cos(Math.toRadians(la1)) * cos(Math.toRadians(la2)) * sin(dLo / 2).pow(2)
    return 12742.0 * atan2(sqrt(a.coerceAtLeast(0.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
}

private fun normCity(raw: String): String {
    val base = raw.substringBefore("(").substringBefore(",").lowercase(Locale.ROOT)
    return Normalizer.normalize(base, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").replace(Regex("[^a-z0-9]+"), " ").trim()
}

private fun isSameHub(first: Journey, last: Journey): Boolean {
    val fl = first.legs.firstOrNull(); val ll = last.legs.lastOrNull()
    if (fl != null && ll != null && fl.fromLat != 0.0 && ll.toLat != 0.0 && geoKm(fl.fromLat, fl.fromLon, ll.toLat, ll.toLon) <= 35.0) return true
    val a = normCity(first.departureCity); val b = normCity(last.arrivalCity)
    return a.isNotEmpty() && b.isNotEmpty() && (a == b || (minOf(a.length, b.length) >= 4 && (a.startsWith("$b ") || b.startsWith("$a "))))
}

fun Trip.toSummary(): TripSummary {
    if (journeys.isEmpty()) return TripSummary(name, name, "No journeys yet", "0h 0m", 0, "0 journeys", 0L, "0 Journeys · 0 Days", false, false)
    val ordered = chronologicalJourneys()
    val first = ordered.first(); val last = ordered.last()
    val endDate = ordered.maxOf { it.arrivalDate() }
    val origin = first.departureCity.ifBlank { name }; val destination = last.arrivalCity.ifBlank { name }
    val df = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()); val yf = DateTimeFormatter.ofPattern("yyyy", Locale.getDefault())
    val dateRange = when {
        first.date == endDate -> "${first.date.format(df)} ${first.date.format(yf)}"
        first.date.year == endDate.year -> "${first.date.format(df)} – ${endDate.format(df)} ${first.date.format(yf)}"
        else -> "${first.date.format(df)} ${first.date.format(yf)} – ${endDate.format(df)} ${endDate.format(yf)}"
    }
    val totalDays = (ChronoUnit.DAYS.between(first.date, endDate) + 1).coerceAtLeast(1L)
    val count = ordered.size
    val totalMinutes = ordered.sumOf { it.durationMinutes() }
    val durStr = if (totalMinutes > 0) (if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes % 60}m") else first.duration
    return TripSummary(
        origin, destination, dateRange, durStr, count,
        if (count == 1) "1 journey" else "$count journeys", totalDays,
        "${if (count == 1) "1 Journey" else "$count Journeys"} · ${if (totalDays == 1L) "1 Day" else "$totalDays Days"}",
        true, ordered.size >= 2 && isSameHub(first, last)
    )
}
