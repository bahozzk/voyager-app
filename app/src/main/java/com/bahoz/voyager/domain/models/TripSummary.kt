package com.bahoz.voyager.domain.models

import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class TripSummary(
    val origin: String,
    val destination: String,
    val dateRange: String,
    val totalDuration: String,
    val journeyCount: Int,
    val journeyCountLabel: String,
    val totalDays: Long = 1L,
    val travelStats: String = "0 Journeys · 0 Days",
    val hasJourneys: Boolean
)

/**
 * Calculates aggregated summary data for a Trip spanning all its sequential journeys.
 */
fun Trip.toSummary(): TripSummary {
    if (journeys.isEmpty()) {
        return TripSummary(
            origin = name,
            destination = name,
            dateRange = "No journeys yet",
            totalDuration = "0h 0m",
            journeyCount = 0,
            journeyCountLabel = "0 journeys",
            totalDays = 0L,
            travelStats = "0 Journeys · 0 Days",
            hasJourneys = false
        )
    }

    val first = journeys.first()
    val last = journeys.last()
    val origin = first.departureCity.ifBlank { name }
    val destination = last.arrivalCity.ifBlank { name }

    val dateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    val yearFormatter = DateTimeFormatter.ofPattern("yyyy", Locale.getDefault())

    val dateRange = if (first.date == last.date) {
        "${first.date.format(dateFormatter)} ${first.date.format(yearFormatter)}"
    } else if (first.date.year == last.date.year) {
        "${first.date.format(dateFormatter)} – ${last.date.format(dateFormatter)} ${first.date.format(yearFormatter)}"
    } else {
        "${first.date.format(dateFormatter)} ${first.date.format(yearFormatter)} – ${last.date.format(dateFormatter)} ${last.date.format(yearFormatter)}"
    }

    // Meaningful travel stats: [N] Journeys · [X] Days
    val totalDays = (ChronoUnit.DAYS.between(first.date, last.date) + 1).coerceAtLeast(1L)
    val count = journeys.size
    val journeysLabel = if (count == 1) "1 Journey" else "$count Journeys"
    val daysLabel = if (totalDays == 1L) "1 Day" else "$totalDays Days"
    val travelStats = "$journeysLabel · $daysLabel"

    // Sum up duration across all journeys
    var totalMinutes = 0L
    journeys.forEach { journey ->
        val dur = journey.duration
        val hours = Regex("(\\d+)\\s*h").find(dur)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val mins = Regex("(\\d+)\\s*m").find(dur)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        totalMinutes += (hours * 60) + mins
    }

    val totalHours = totalMinutes / 60
    val remMinutes = totalMinutes % 60
    val totalDurationStr = if (totalMinutes > 0) {
        if (totalHours > 0) "${totalHours}h ${remMinutes}m" else "${remMinutes}m"
    } else {
        first.duration
    }

    val label = if (count == 1) "1 journey" else "$count journeys"

    return TripSummary(
        origin = origin,
        destination = destination,
        dateRange = dateRange,
        totalDuration = totalDurationStr,
        journeyCount = count,
        journeyCountLabel = label,
        totalDays = totalDays,
        travelStats = travelStats,
        hasJourneys = true
    )
}
