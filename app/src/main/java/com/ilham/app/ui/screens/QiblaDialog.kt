package com.ilham.app.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ilham.app.data.CityLocation
import com.ilham.app.data.QiblaCalculator
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun QiblaDialog(
    isArabic: Boolean,
    city: CityLocation,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qiblaBearing = remember(city) { QiblaCalculator.bearingDegrees(city.latitude, city.longitude) }
    val distanceKm = remember(city) { QiblaCalculator.distanceKm(city.latitude, city.longitude) }
    var azimuth by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                azimuth = (deg + 360f) % 360f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val relativeAngle = ((qiblaBearing - azimuth + 360.0) % 360.0).toFloat()
    val isAligned = abs(if (relativeAngle > 180f) 360f - relativeAngle else relativeAngle) <= 6f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isArabic) "اتجاه القبلة — ${city.nameAr}" else "Qibla — ${city.nameEn}")
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .size(72.dp)
                        .rotate(relativeAngle)
                )
                Text(
                    text = if (isArabic) {
                        "الزاوية نحو الكعبة: ${qiblaBearing.roundToInt()}°"
                    } else {
                        "Bearing to Kaaba: ${qiblaBearing.roundToInt()}°"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isArabic) {
                        "المسافة إلى مكة: ${distanceKm.roundToInt()} كم"
                    } else {
                        "Distance to Makkah: ${distanceKm.roundToInt()} km"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isAligned) {
                    Text(
                        text = if (isArabic) "أنت متجه نحو القبلة الآن" else "Aligned with Qibla",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}
