package com.ilham.app.data

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0

    fun bearingDegrees(latitude: Double, longitude: Double): Double {
        val lat1 = latitude * PI / 180.0
        val lat2 = KAABA_LAT * PI / 180.0
        val dLng = (KAABA_LNG - longitude) * PI / 180.0

        val y = sin(dLng)
        val x = cos(lat1) * kotlin.math.tan(lat2) - sin(lat1) * cos(dLng)
        val bearing = atan2(y, x) * 180.0 / PI
        return (bearing + 360.0) % 360.0
    }

    fun distanceKm(latitude: Double, longitude: Double): Double {
        val dLat = (KAABA_LAT - latitude) * PI / 180.0
        val dLng = (KAABA_LNG - longitude) * PI / 180.0
        val lat1 = latitude * PI / 180.0
        val lat2 = KAABA_LAT * PI / 180.0

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }
}
