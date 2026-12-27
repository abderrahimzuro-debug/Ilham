package com.ilham.app.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.function.Consumer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String
)

/**
 * Provides safe, permission-checked GPS/Network location lookup and live
 * hardware compass azimuth with graceful fallback on devices without a magnetometer.
 */
object LocationAndCompassHelper {

    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): DeviceLocation? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = try {
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            } catch (_: SecurityException) {
                null
            }
            if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                best = loc
            }
        }
        return best?.let {
            DeviceLocation(
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = it.accuracy,
                provider = it.provider ?: "unknown"
            )
        }
    }

    /**
     * Asynchronously requests a fresh fix. On API 30+ uses
     * [LocationManager.getCurrentLocation] with the GPS provider; on API 29
     * (and whenever no fresh fix arrives) falls back to the best last-known
     * location. [callback] is always invoked exactly once (null on failure),
     * on the main thread where the platform supports it.
     */
    @SuppressLint("MissingPermission")
    fun requestCurrentLocation(context: Context, callback: (DeviceLocation?) -> Unit) {
        if (!hasLocationPermission(context)) {
            callback(null)
            return
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            callback(getBestLastKnownLocation(context))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    LocationManager.GPS_PROVIDER
                } else {
                    LocationManager.NETWORK_PROVIDER
                }
                lm.getCurrentLocation(
                    provider,
                    null,
                    ContextCompat.getMainExecutor(context),
                    Consumer<Location> { loc ->
                        callback(
                            loc?.let {
                                DeviceLocation(it.latitude, it.longitude, it.accuracy, it.provider ?: provider)
                            } ?: getBestLastKnownLocation(context)
                        )
                    }
                )
            } catch (_: Exception) {
                callback(getBestLastKnownLocation(context))
            }
        } else {
            callback(getBestLastKnownLocation(context))
        }
    }

    fun isCompassSensorAvailable(context: Context): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    /**
     * Exact great-circle Qibla bearing in degrees clockwise from True North [0, 360).
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        require(latitude.isFinite() && longitude.isFinite()) { "latitude/longitude must be finite" }
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "latitude/longitude out of range" }
        val userLat = Math.toRadians(latitude)
        val userLon = Math.toRadians(longitude)
        val kaabaLat = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON) - userLon
        val y = sin(dLon) * cos(kaabaLat)
        val x = cos(userLat) * sin(kaabaLat) - sin(userLat) * cos(kaabaLat) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    fun registerCompassListener(
        context: Context,
        onAzimuthChanged: (Float) -> Unit
    ): (() -> Unit)? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return null
        val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            return null
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMag = false
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        onAzimuthChanged(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMag = true
                    }
                }
                if (rotationSensor == null && hasGravity && hasMag) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        onAzimuthChanged(deg)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }

        return { sm.unregisterListener(listener) }
    }
}
