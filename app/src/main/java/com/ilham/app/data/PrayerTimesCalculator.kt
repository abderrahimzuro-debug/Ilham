package com.ilham.app.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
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
    val longitude: Double,
    /** IANA time zone of the city itself, so its wall-clock prayer times are
     *  correct even when the device is in a different time zone (travel). */
    val tzId: String = "Africa/Algiers"
)

data class ComputedPrayerTime(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val hour: Int,
    val minute: Int,
    val timeMillis: Long,
    val formatted: String,
    val isNext: Boolean = false,
    /** True when this day's time came from a high-latitude fallback rule
     *  (the sun never reached the method's angle / never rose or set). */
    val isFallback: Boolean = false
)

object PrayerTimesCalculator {
    const val DEFAULT_LAT = 36.7538
    const val DEFAULT_LNG = 3.0588

    /** Effective latitude used only by the polar-day/night fallback, where the
     *  sun never rises or never sets and event offsets are borrowed from the
     *  nearest latitude (45°) at which every event is astronomically defined. */
    const val FALLBACK_LATITUDE = 45.0

    val cities = listOf(
        CityLocation("algiers", "الجزائر العاصمة", "Algiers", 36.7538, 3.0588, tzId = "Africa/Algiers"),
        CityLocation("el_amra", "العامرة (عين الدفلى)", "El Amra (Ain Defla)", 36.2667, 1.8500, tzId = "Africa/Algiers"),
        CityLocation("oran", "وهران", "Oran", 35.6971, -0.6308, tzId = "Africa/Algiers"),
        CityLocation("constantine", "قسنطينة", "Constantine", 36.3650, 6.6147, tzId = "Africa/Algiers"),
        CityLocation("annaba", "عنابة", "Annaba", 36.9000, 7.7667, tzId = "Africa/Algiers"),
        CityLocation("setif", "سطيف", "Setif", 36.1911, 5.4137, tzId = "Africa/Algiers"),
        CityLocation("blida", "البليدة", "Blida", 36.4700, 2.8300, tzId = "Africa/Algiers"),
        CityLocation("tlemcen", "تلمسان", "Tlemcen", 34.8783, -1.3150, tzId = "Africa/Algiers"),
        CityLocation("bejaia", "بجاية", "Bejaia", 36.7509, 5.0567, tzId = "Africa/Algiers"),
        CityLocation("ouargla", "ورقلة", "Ouargla", 31.9500, 5.3167, tzId = "Africa/Algiers"),
        CityLocation("makkah", "مكة المكرمة", "Makkah", 21.4225, 39.8262, tzId = "Asia/Riyadh"),
        CityLocation("madinah", "المدينة المنورة", "Madinah", 24.4672, 39.6111, tzId = "Asia/Riyadh"),
        CityLocation("cairo", "القاهرة", "Cairo", 30.0444, 31.2357, tzId = "Africa/Cairo"),
        CityLocation("tunis", "تونس", "Tunis", 36.8065, 10.1815, tzId = "Africa/Tunis"),
        CityLocation("rabat", "الرباط", "Rabat", 34.0209, -6.8416, tzId = "Africa/Casablanca")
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

    /**
     * Computes today's six prayer times for [latitude]/[longitude].
     *
     * @param timeZoneId IANA zone whose wall clock the results belong to (the
     * city's own zone for built-in cities). Null = device zone (used for GPS
     * auto-location, where the device zone is the location's zone).
     * @param nowMillis an absolute instant; the "today" date is taken in [timeZoneId].
     *
     * High-latitude handling (previously silent clamped garbage times):
     * - If the sun reaches sunrise/sunset but not the Fajr/Isha depression
     *   angle, that prayer is placed as the same fraction of the night that
     *   its angle is of a 60° night (angle-based rule), preserving order.
     * - In polar day/night (sun never rises/sets), event offsets are borrowed
     *   from [FALLBACK_LATITUDE] on the same date; results are flagged
     *   [ComputedPrayerTime.isFallback].
     * - A final guard falls back to that same borrowed day-shape whenever
     *   the six rounded minutes are not strictly increasing (near-pole
     *   geometry where |lat - decl| ~ 90 degrees collapses the Asr angle
     *   onto noon/sunset).
     * `timeMillis` values are absolute instants built from *unwrapped* hour
     * floats, so a prayer past midnight (e.g. Isha 00:30) stays after Maghrib
     * instead of wrapping to the previous evening.
     */
    fun calculateToday(
        latitude: Double = DEFAULT_LAT,
        longitude: Double = DEFAULT_LNG,
        methodId: String = "MWL",
        hanafiAsr: Boolean = false,
        minuteOffset: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String? = null
    ): List<ComputedPrayerTime> {
        require(latitude.isFinite() && longitude.isFinite()) { "latitude/longitude must be finite" }
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "latitude/longitude out of range" }

        val method = methodById(methodId)
        val tz = timeZoneId?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(nowMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val (decl, eqTime) = sunPosition(jd)

        // Solar noon never depends on latitude and is always defined.
        val dhuhr = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTime)
        val asrShadow = if (hanafiAsr) 2.0 else 1.0

        // Day shape (unwrapped hours: fajr, sunrise, dhuhr, asr, maghrib,
        // isha) at a latitude where every event is defined. Used only by the
        // polar/degenerate fallbacks.
        fun shapeAt(effLat: Double): DoubleArray {
            val sHa = hourAngle(effLat, decl, -0.833)
            val sRise = dhuhr - sHa / 15.0
            val sSet = dhuhr + sHa / 15.0
            val f = dhuhr - hourAngle(effLat, decl, -method.fajrAngle) / 15.0
            val a = dhuhr + asrHourAngle(effLat, decl, asrShadow) / 15.0
            val i = if (method.ishaIntervalMinutes != null) {
                sSet + method.ishaIntervalMinutes / 60.0
            } else {
                dhuhr + hourAngle(effLat, decl, -(method.ishaAngle ?: 17.0)) / 15.0
            }
            return doubleArrayOf(f, sRise, dhuhr, a, sSet, i)
        }

        var isFallback = false
        var values: DoubleArray
        val sunriseHa = hourAngleOrNull(latitude, decl, -0.833)
        if (sunriseHa == null) {
            // Polar day/night today: borrow the whole day-shape from the
            // nearest latitude at which sunrise always exists, anchored on
            // today's (latitude-independent) solar noon.
            isFallback = true
            values = shapeAt(if (latitude >= 0) FALLBACK_LATITUDE else -FALLBACK_LATITUDE)
        } else {
            val sRise = dhuhr - sunriseHa / 15.0
            val sSet = dhuhr + sunriseHa / 15.0
            val nightHours = 24.0 - 2.0 * sunriseHa / 15.0

            val fajrHa = hourAngleOrNull(latitude, decl, -method.fajrAngle)
            val f: Double
            if (fajrHa != null) {
                f = dhuhr - fajrHa / 15.0
            } else {
                // Sun never dips to the Fajr angle: same fraction of the
                // night as the angle is of 60 degrees (angle-based rule).
                isFallback = true
                f = sRise - (method.fajrAngle / 60.0) * nightHours
            }

            val asrHa = asrHourAngleOrNull(latitude, decl, asrShadow)
            val a: Double
            if (asrHa != null) {
                a = dhuhr + asrHa / 15.0
            } else {
                isFallback = true
                val effLat = if (latitude >= 0) FALLBACK_LATITUDE else -FALLBACK_LATITUDE
                a = dhuhr + asrHourAngle(effLat, decl, asrShadow) / 15.0
            }

            val i: Double
            if (method.ishaIntervalMinutes != null) {
                i = sSet + method.ishaIntervalMinutes / 60.0
            } else {
                val ishaHa = hourAngleOrNull(latitude, decl, -(method.ishaAngle ?: 17.0))
                if (ishaHa != null) {
                    i = dhuhr + ishaHa / 15.0
                } else {
                    isFallback = true
                    i = sSet + ((method.ishaAngle ?: 17.0) / 60.0) * nightHours
                }
            }
            values = doubleArrayOf(f, sRise, dhuhr, a, sSet, i)
        }

        val offsetHours = minuteOffset / 60.0

        // Rounded-minute order guard: near the poles |lat - decl| can reach
        // ~90 degrees, where tan() explodes and the Asr hour angle collapses
        // onto noon/sunset (Asr == Dhuhr, or Asr after Maghrib) even though
        // sunrise formally exists. If the six rounded minutes are not
        // strictly increasing, fall back to the effective-latitude shape.
        fun roundedMinutes(vals: DoubleArray): LongArray =
            LongArray(vals.size) { floor((vals[it] + offsetHours) * 60.0 + 0.5).toLong() }
        fun strictlyIncreasing(xs: LongArray): Boolean {
            for (k in 1 until xs.size) {
                if (xs[k - 1] >= xs[k]) return false
            }
            return true
        }
        var totalMinutes = roundedMinutes(values)
        if (!strictlyIncreasing(totalMinutes)) {
            isFallback = true
            values = shapeAt(if (latitude >= 0) FALLBACK_LATITUDE else -FALLBACK_LATITUDE)
            totalMinutes = roundedMinutes(values)
        }

        val names = listOf(
            "fajr" to ("الفجر" to "Fajr"),
            "sunrise" to ("الشروق" to "Sunrise"),
            "dhuhr" to ("الظهر" to "Dhuhr"),
            "asr" to ("العصر" to "Asr"),
            "maghrib" to ("المغرب" to "Maghrib"),
            "isha" to ("العشاء" to "Isha")
        )

        val startOfDayMillis = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val items = names.mapIndexed { idx, (key, prayerNames) ->
            // Both the wall clock (wrapped) and the absolute instant
            // (unwrapped) derive from the same rounded minute count, so a
            // 00:30 Isha stays after a 23:00 Maghrib in absolute terms.
            val totalMinutesForPrayer = totalMinutes[idx]
            val wrappedMinutes = ((totalMinutesForPrayer % 1440L) + 1440L) % 1440L
            val h = (wrappedMinutes / 60L).toInt()
            val m = (wrappedMinutes % 60L).toInt()
            ComputedPrayerTime(
                key = key,
                nameAr = prayerNames.first,
                nameEn = prayerNames.second,
                hour = h,
                minute = m,
                timeMillis = startOfDayMillis + totalMinutesForPrayer * 60_000L,
                formatted = String.format(Locale.US, "%02d:%02d", h, m),
                isFallback = isFallback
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

    /** Hour angle in degrees, or null when the sun never reaches [alt] today
     *  (cosH outside [-1, 1]: polar day/night or a depression angle the sun
     *  never dips to). Never clamped into a fake value. */
    private fun hourAngleOrNull(lat: Double, decl: Double, alt: Double): Double? {
        val cosH = (sinDeg(alt) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        if (!cosH.isFinite() || cosH < -1.0 || cosH > 1.0) return null
        return acosDeg(cosH)
    }

    private fun hourAngle(lat: Double, decl: Double, alt: Double): Double {
        val cosH = (sinDeg(alt) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(cosH.coerceIn(-1.0, 1.0))
    }

    private fun asrHourAngleOrNull(lat: Double, decl: Double, shadowFactor: Double): Double? {
        val angle = -arccotDeg(shadowFactor + tanDeg(abs(lat - decl)))
        return hourAngleOrNull(lat, decl, -angle)
    }

    private fun asrHourAngle(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = -arccotDeg(shadowFactor + tanDeg(abs(lat - decl)))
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
