package com.ilham.app.data

import android.content.Context
import com.ilham.app.sensors.LocationAndCompassHelper

/**
 * Resolved location used for prayer-time computation.
 *
 * - GPS mode ([isGps] == true): the user's stored fix; [timeZoneId] is null,
 *   meaning "device time zone" — correct because the device is physically at
 *   that location.
 * - City mode: the built-in city selected in Settings, computed in that
 *   city's own IANA time zone ([timeZoneId] non-null).
 */
data class PrayerLocation(
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String?,
    val cityId: String
) {
    val isGps: Boolean get() = timeZoneId == null
}

/**
 * Single source of truth for "which coordinates + time zone do prayer times
 * use", shared by the Home screen, the adhan scheduler, the Qibla views and
 * the compass card, so every surface always agrees.
 *
 * GPS is only used when the user explicitly enabled it in Settings (which is
 * also where the location permission is requested). Until a fix has been
 * stored, resolution silently falls back to the selected city.
 */
object PrayerLocationResolver {

    fun resolve(prefs: IlhamPreferences): PrayerLocation {
        if (prefs.useAutoLocation) {
            val lat = prefs.autoLatitude?.toDoubleOrNull()
            val lng = prefs.autoLongitude?.toDoubleOrNull()
            if (lat != null && lng != null && lat.isFinite() && lng.isFinite() &&
                lat in -90.0..90.0 && lng in -180.0..180.0
            ) {
                return PrayerLocation(lat, lng, timeZoneId = null, cityId = prefs.cityId)
            }
        }
        val city = PrayerTimesCalculator.cityById(prefs.cityId)
        return PrayerLocation(city.latitude, city.longitude, city.tzId, city.id)
    }

    /** Stores the best last-known fix (permission must already be granted). */
    fun refreshAutoLocation(context: Context): Boolean {
        if (!LocationAndCompassHelper.hasLocationPermission(context)) return false
        val loc = LocationAndCompassHelper.getBestLastKnownLocation(context) ?: return false
        val prefs = IlhamPreferences(context)
        prefs.autoLatitude = loc.latitude.toString()
        prefs.autoLongitude = loc.longitude.toString()
        return true
    }

    /** Requests a fresh fix and stores it. [onDone] receives the fix if one
     *  was obtained (null otherwise); it runs on the main thread. */
    fun requestAndStoreLocation(context: Context, onDone: (Boolean) -> Unit) {
        if (!LocationAndCompassHelper.hasLocationPermission(context)) {
            onDone(false)
            return
        }
        LocationAndCompassHelper.requestCurrentLocation(context) { loc ->
            if (loc != null) {
                val prefs = IlhamPreferences(context)
                prefs.autoLatitude = loc.latitude.toString()
                prefs.autoLongitude = loc.longitude.toString()
                onDone(true)
            } else {
                onDone(refreshAutoLocation(context))
            }
        }
    }
}
