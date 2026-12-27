package com.ilham.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PrayerTimesCalculatorTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }.timeInMillis

    private fun algiers(nowMillis: Long, minuteOffset: Int = 0) =
        PrayerTimesCalculator.calculateToday(
            latitude = 36.7538,
            longitude = 3.0588,
            methodId = "MWL",
            hanafiAsr = false,
            minuteOffset = minuteOffset,
            nowMillis = nowMillis
        )

    private fun minutesOf(formatted: String): Int {
        val parts = formatted.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    @Test
    fun allSixPrayersAreStrictlyOrderedForAlgiers() {
        val prayers = algiers(millis(2026, 6, 15, 12, 0))
        assertEquals(
            listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"),
            prayers.map { it.key }
        )
        val times = prayers.map { it.timeMillis }
        assertEquals(times.sorted(), times)
        assertEquals(times.distinct().size, times.size)
    }

    @Test
    fun nextPrayerBeforeDawnIsFajr() {
        val prayers = algiers(millis(2026, 6, 15, 0, 30))
        assertEquals("fajr", prayers.first { it.isNext }.key)
        assertEquals(1, prayers.count { it.isNext })
    }

    @Test
    fun minuteOffsetShiftsFormattedTimes() {
        val now = millis(2026, 1, 15, 12, 0)
        val base = algiers(now, minuteOffset = 0).first { it.key == "fajr" }
        val shifted = algiers(now, minuteOffset = 10).first { it.key == "fajr" }
        val diff = (minutesOf(shifted.formatted) - minutesOf(base.formatted) + 1440) % 1440
        assertEquals(10, diff)
    }

    @Test
    fun unknownCityAndMethodFallBackToDefaults() {
        assertEquals(PrayerTimesCalculator.cities.first(), PrayerTimesCalculator.cityById("no-such-city"))
        assertEquals(PrayerTimesCalculator.methods.first(), PrayerTimesCalculator.methodById("no-such-method"))
    }

    @Test
    fun countdownFormatsFutureAndWrapsPastTargetsByOneDay() {
        val now = millis(2026, 6, 15, 12, 0)
        assertEquals(
            "02:03:04",
            PrayerTimesCalculator.formatCountdown(now + 7_384_000L, now)
        )
        assertEquals(
            "23:00:00",
            PrayerTimesCalculator.formatCountdown(now - 3_600_000L, now)
        )
    }

    @Test
    fun highLatitudePrayersRemainStrictlyOrderedAndDistinct() {
        // Regression: hour angles were clamped into [-1, 1] before acos(), so
        // at high latitudes several prayers collapsed onto the same fake time
        // (e.g. lat 85 -> fajr=sunrise=asr=maghrib=isha=00:07).
        for (lat in listOf(48.0, 60.0, 70.0, 85.0, -60.0, -75.0)) {
            val prayers = PrayerTimesCalculator.calculateToday(
                latitude = lat,
                longitude = 10.0,
                methodId = "MWL",
                hanafiAsr = false,
                minuteOffset = 0,
                nowMillis = millis(2026, 6, 21, 12, 0),
                timeZoneId = "UTC"
            )
            val times = prayers.map { it.timeMillis }
            assertEquals("lat=$lat not ordered: $times", times.sorted(), times)
            assertEquals("lat=$lat collapsed times: $times", times.size, times.distinct().size)
        }
    }

    @Test
    fun polarDayIsFlaggedAsFallback() {
        val prayers = PrayerTimesCalculator.calculateToday(
            latitude = 85.0,
            longitude = 10.0,
            methodId = "MWL",
            hanafiAsr = false,
            minuteOffset = 0,
            nowMillis = millis(2026, 6, 21, 12, 0),
            timeZoneId = "UTC"
        )
        assertTrue(prayers.all { it.isFallback })
    }

    @Test
    fun cityTimeZoneMakesFormattedTimesLocationIndependent() {
        // A city must render in its own time zone: computing Makkah with an
        // explicit Asia/Riyadh zone must match computing it while the device
        // default zone is Asia/Riyadh.
        val instant = millis(2026, 6, 15, 12, 0)
        val withCityTz = PrayerTimesCalculator.calculateToday(
            latitude = 21.4225,
            longitude = 39.8262,
            methodId = "MWL",
            nowMillis = instant,
            timeZoneId = "Asia/Riyadh"
        ).map { it.formatted }
        val previous = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Riyadh"))
            val withDeviceTz = PrayerTimesCalculator.calculateToday(
                latitude = 21.4225,
                longitude = 39.8262,
                methodId = "MWL",
                nowMillis = instant,
                timeZoneId = null
            ).map { it.formatted }
            assertEquals(withCityTz, withDeviceTz)
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun nanLatitudeIsRejected() {
        PrayerTimesCalculator.calculateToday(
            latitude = Double.NaN,
            longitude = 0.0,
            nowMillis = millis(2026, 6, 21, 12, 0)
        )
    }
}
