package com.ilham.app.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class CalculationMethod(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaIntervalMinutes: Int? = null
)

data class CityLocation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double
)

data class ComputedPrayerTime(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val hour: Int,
    val minute: Int,
    val timeMillis: Long,
    val formatted: String,
    val isNext: Boolean = false
)

object PrayerTimesCalculator {
    const val DEFAULT_LAT = 36.7538
    const val DEFAULT_LNG = 3.0588

    val cities = listOf(
        CityLocation("algiers", "الجزائر العاصمة", "Algiers", 36.7538, 3.0588),
        CityLocation("el_amra", "العامرة (عين الدفلى)", "El Amra (Ain Defla)", 36.2667, 1.8500),
        CityLocation("oran", "وهران", "Oran", 35.6971, -0.6308),
        CityLocation("constantine", "قسنطينة", "Constantine", 36.3650, 6.6147),
        CityLocation("annaba", "عنابة", "Annaba", 36.9000, 7.7667),
        CityLocation("setif", "سطيف", "Setif", 36.1911, 5.4137),
        CityLocation("blida", "البليدة", "Blida", 36.4700, 2.8300),
        CityLocation("tlemcen", "تلمسان", "Tlemcen", 34.8783, -1.3150),
        CityLocation("bejaia", "بجاية", "Bejaia", 36.7509, 5.0567),
        CityLocation("ouargla", "ورقلة", "Ouargla", 31.9500, 5.3167),
        CityLocation("makkah", "مكة المكرمة", "Makkah", 21.4225, 39.8262),
        CityLocation("madinah", "المدينة المنورة", "Madinah", 24.4672, 39.6111),
        CityLocation("cairo", "القاهرة", "Cairo", 30.0444, 31.2357),
        CityLocation("tunis", "تونس", "Tunis", 36.8065, 10.1815),
        CityLocation("rabat", "الرباط", "Rabat", 34.0209, -6.8416)
    )

    fun cityById(id: String): CityLocation =
        cities.firstOrNull { it.id == id } ?: cities.first()

    val methods = listOf(
        CalculationMethod("MWL", "رابطة العالم الإسلامي (الجزائر)", "Muslim World League", 18.0, 17.0),
        CalculationMethod("EGYPT", "الهيئة المصرية العامة", "Egyptian General Authority", 19.5, 17.5),
        CalculationMethod("UMM_AL_QURA", "أم القرى", "Umm al-Qura", 18.5, ishaIntervalMinutes = 90),
        CalculationMethod("ISNA", "أمريكا الشمالية (ISNA)", "ISNA", 15.0, 15.0)
    )

    fun methodById(id: String): CalculationMethod =
        methods.firstOrNull { it.id == id } ?: methods.first()

    fun calculateToday(
        latitude: Double = DEFAULT_LAT,
        longitude: Double = DEFAULT_LNG,
        methodId: String = "MWL",
        hanafiAsr: Boolean = false,
        minuteOffset: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ComputedPrayerTime> {
        val method = methodById(methodId)
        val tz = TimeZone.getDefault()
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(nowMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val (decl, eqTime) = sunPosition(jd)

        val dhuhr = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTime)
        val sunrise = dhuhr - hourAngle(latitude, decl, -0.833) / 15.0
        val sunset = dhuhr + hourAngle(latitude, decl, -0.833) / 15.0
        val fajr = dhuhr - hourAngle(latitude, decl, -method.fajrAngle) / 15.0
        val asrShadow = if (hanafiAsr) 2.0 else 1.0
        val asr = dhuhr + asrHourAngle(latitude, decl, asrShadow) / 15.0
        val isha = if (method.ishaIntervalMinutes != null) {
            sunset + method.ishaIntervalMinutes / 60.0
        } else {
            dhuhr + hourAngle(latitude, decl, -(method.ishaAngle ?: 17.0)) / 15.0
        }

        val offsetHours = minuteOffset / 60.0
        val raw = listOf(
            Triple("fajr", "الفجر" to "Fajr", fajr + offsetHours),
            Triple("sunrise", "الشروق" to "Sunrise", sunrise + offsetHours),
            Triple("dhuhr", "الظهر" to "Dhuhr", dhuhr + offsetHours),
            Triple("asr", "العصر" to "Asr", asr + offsetHours),
            Triple("maghrib", "المغرب" to "Maghrib", sunset + offsetHours),
            Triple("isha", "العشاء" to "Isha", isha + offsetHours)
        )

        val items = raw.map { (key, names, hoursFloat) ->
            val fixed = fixHour(hoursFloat + 0.5 / 60.0)
            val h = floor(fixed).toInt().coerceIn(0, 23)
            val m = floor((fixed - h) * 60.0).toInt().coerceIn(0, 59)
            val itemCal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            ComputedPrayerTime(
                key = key,
                nameAr = names.first,
                nameEn = names.second,
                hour = h,
                minute = m,
                timeMillis = itemCal.timeInMillis,
                formatted = String.format(Locale.US, "%02d:%02d", h, m)
            )
        }

        val nextIdx = items.indexOfFirst { it.key != "sunrise" && it.timeMillis > nowMillis }
        return if (nextIdx >= 0) {
            items.mapIndexed { idx, item -> item.copy(isNext = idx == nextIdx) }
        } else {
            items.mapIndexed { idx, item -> item.copy(isNext = idx == 0) }
        }
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
        val diff = if (targetMillis > nowMillis) targetMillis - nowMillis else targetMillis + 86_400_000L - nowMillis
        val totalSeconds = (diff / 1000L).coerceAtLeast(0L)
        val h = totalSeconds / 3600L
        val m = (totalSeconds % 3600L) / 60L
        val s = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqTime = q / 15.0 - fixHour(ra)
        return decl to eqTime
    }

    private fun hourAngle(lat: Double, decl: Double, alt: Double): Double {
        val cosH = (sinDeg(alt) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(cosH.coerceIn(-1.0, 1.0))
    }

    private fun asrHourAngle(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = -arccotDeg(shadowFactor + tanDeg(kotlin.math.abs(lat - decl)))
        return hourAngle(lat, decl, -angle)
    }

    private fun degToRad(d: Double) = d * PI / 180.0
    private fun radToDeg(r: Double) = r * 180.0 / PI
    private fun sinDeg(d: Double) = sin(degToRad(d))
    private fun cosDeg(d: Double) = cos(degToRad(d))
    private fun tanDeg(d: Double) = tan(degToRad(d))
    private fun asinDeg(x: Double) = radToDeg(asin(x))
    private fun acosDeg(x: Double) = radToDeg(acos(x))
    private fun atan2Deg(y: Double, x: Double) = radToDeg(atan2(y, x))
    private fun arccotDeg(x: Double) = radToDeg(atan(1.0 / x))

    private fun fixAngle(a: Double): Double {
        val r = a - 360.0 * floor(a / 360.0)
        return if (r < 0) r + 360.0 else r
    }

    private fun fixHour(h: Double): Double {
        val r = h - 24.0 * floor(h / 24.0)
        return if (r < 0) r + 24.0 else r
    }
}
