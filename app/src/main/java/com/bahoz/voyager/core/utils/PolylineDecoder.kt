package com.bahoz.voyager.core.utils

import org.osmdroid.util.GeoPoint
import kotlin.math.pow

/**
 * Utility to decode encoded polylines (Google/MOTIS precision 5 & 6) into OpenStreetMap GeoPoints.
 */
object PolylineDecoder {

    /**
     * Decodes an Encoded Polyline string into a list of GeoPoints.
     * MOTIS / Transitous routing engine uses precision = 6 (1E6).
     * Google standard polylines use precision = 5 (1E5).
     */
    fun decode(encodedPath: String, precision: Int = 6): List<GeoPoint> {
        val factor = 10.0.pow(precision.toDouble())

        val len = encodedPath.length
        val path = mutableListOf<GeoPoint>()
        var index = 0
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) break
                b = encodedPath[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                if (index >= len) break
                b = encodedPath[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            val latitude = lat.toDouble() / factor
            val longitude = lng.toDouble() / factor
            if (latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                path.add(GeoPoint(latitude, longitude))
            }
        }

        // If precision 6 yielded no valid coordinates, fallback to precision 5
        if (path.isEmpty() && precision == 6) {
            return decode(encodedPath, precision = 5)
        }

        return path
    }
}
