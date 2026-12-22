package com.bahoz.voyager.core.utils

import java.time.Duration

object DurationFormatter {
    fun formatTransfer(duration: Duration): String {
        val minutes = duration.toMinutes()
        return if (minutes >= 60) {
            val hours = minutes / 60
            val remainingMinutes = minutes % 60
            "${hours}h ${remainingMinutes}m"
        } else {
            "$minutes min"
        }
    }
}
