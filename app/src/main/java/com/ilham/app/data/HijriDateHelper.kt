package com.ilham.app.data

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar

object HijriDateHelper {
    private val arabicMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val englishMonths = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun formatToday(isArabic: Boolean): String {
        val hijri = IslamicCalendar()
        val day = hijri.get(IcuCalendar.DAY_OF_MONTH)
        val monthIdx = hijri.get(IcuCalendar.MONTH).coerceIn(0, 11)
        val year = hijri.get(IcuCalendar.YEAR)
        return if (isArabic) {
            "$day ${arabicMonths[monthIdx]} $year هـ"
        } else {
            "$day ${englishMonths[monthIdx]} $year AH"
        }
    }
}
