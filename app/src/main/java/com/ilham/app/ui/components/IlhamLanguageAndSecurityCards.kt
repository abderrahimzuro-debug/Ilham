package com.ilham.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.i18n.IlhamLanguageRegistry
import com.ilham.app.security.IlhamSecurityGuard
import com.ilham.app.sensors.LocationAndCompassHelper
import kotlin.math.roundToInt

@Composable
fun IlhamLanguageSelectorCard(
    selectedCode: String,
    isArabic: Boolean,
    onSelectLanguage: (String) -> Unit
) {
    IlhamSettingsGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = if (isArabic) "اللغة (29 لغة للواجهة والإعدادات فقط)" else "Language (29 UI & Settings Languages)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        IlhamLanguageRegistry.supportedLanguages.forEach { lang ->
            val selected = lang.code == selectedCode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLanguage(lang.code) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = lang.nativeName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lang.englishName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun IlhamSecurityStatusCard(isArabic: Boolean) {
    val context = LocalContext.current
    val report = remember { IlhamSecurityGuard.runIntegrityCheck(context) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "حالة حماية التطبيق" else "App Security Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (report.isClean) {
                        if (isArabic) "لم يتم رصد نشاط مشبوه — التحقق من الروابط الآمنة فعّال." else "No suspicious activity detected — HTTPS allowlist active."
                    } else {
                        if (isArabic) "تنبيهات: ${report.warnings.joinToString(" • ")}" else "Warnings: ${report.warnings.joinToString(" • ")}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun IlhamLiveCompassCard(
    latitude: Double,
    longitude: Double,
    isArabic: Boolean
) {
    val context = LocalContext.current
    val sensorAvailable = remember { LocationAndCompassHelper.isCompassSensorAvailable(context) }
    val qiblaBearing = remember(latitude, longitude) {
        LocationAndCompassHelper.calculateQiblaBearing(latitude, longitude)
    }
    var azimuth by remember { mutableFloatStateOf(0f) }

    DisposableEffect(sensorAvailable) {
        val unregister = if (sensorAvailable) {
            LocationAndCompassHelper.registerCompassListener(context) { azimuth = it }
        } else {
            null
        }
        onDispose { unregister?.invoke() }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "اتجاه القبلة: ${qiblaBearing.roundToInt()}°" else "Qibla Bearing: ${qiblaBearing.roundToInt()}°",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (sensorAvailable) {
                        val delta = ((qiblaBearing - azimuth + 360.0) % 360.0).roundToInt()
                        if (isArabic) "البوصلة المباشرة تعمل — الانحراف عن اتجاهك: $delta°" else "Live compass active — offset from heading: $delta°"
                    } else {
                        if (isArabic) "لا يتوفر حساس بوصلة في هذا الجهاز؛ استخدم الزاوية أعلاه." else "Compass sensor unavailable on this device; use bearing above."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
