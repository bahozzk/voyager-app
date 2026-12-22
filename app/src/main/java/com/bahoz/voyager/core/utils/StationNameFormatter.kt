package com.bahoz.voyager.core.utils

/**
 * Backward-compatible wrapper delegating to [RailwayNameFormatter].
 */
object StationNameFormatter {

    fun format(name: String?): String {
        return RailwayNameFormatter.format(name)
    }
}
