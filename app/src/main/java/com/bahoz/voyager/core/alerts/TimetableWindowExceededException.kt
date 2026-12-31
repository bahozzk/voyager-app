package com.bahoz.voyager.core.alerts

import java.io.IOException
import java.time.LocalDate

class TimetableWindowExceededException(
    val lastAvailableDate: LocalDate,
    val requestedDate: LocalDate,
    message: String
) : IOException(message) {
    companion object {
        private val WINDOW_REGEX = Regex(
            """outside of loaded timetable window\s*\[\s*(\d{4}-\d{2}-\d{2})(?:[ T]\d{2}:\d{2}(?::\d{2})?)?,\s*(\d{4}-\d{2}-\d{2})(?:[ T](\d{2}:\d{2})(?::\d{2})?)?\s*([\[\]])""",
            RegexOption.IGNORE_CASE
        )

        fun fromErrorBody(body: String, requestedDate: LocalDate): TimetableWindowExceededException? {
            if (body.isBlank()) return null
            val m = WINDOW_REGEX.find(body) ?: return null
            val start = runCatching { LocalDate.parse(m.groupValues[1]) }.getOrNull() ?: return null
            if (requestedDate.isBefore(start)) return null
            val end = runCatching { LocalDate.parse(m.groupValues[2]) }.getOrNull() ?: return null
            val endTime = m.groupValues[3]
            val bracket = m.groupValues[4]
            val lastOk = if (bracket == "[" && (endTime.isBlank() || endTime == "00:00")) end.minusDays(1) else end
            return TimetableWindowExceededException(lastOk, requestedDate, "Timetable loaded until $lastOk")
        }
    }
}
