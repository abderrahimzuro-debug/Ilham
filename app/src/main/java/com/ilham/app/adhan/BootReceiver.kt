package com.ilham.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.PrayerTimesCalculator

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val prefs = IlhamPreferences(context)
            val city = PrayerTimesCalculator.cityById(prefs.cityId)
            val prayers = PrayerTimesCalculator.calculateToday(
                latitude = city.latitude,
                longitude = city.longitude,
                methodId = prefs.calculationMethodId,
                hanafiAsr = prefs.hanafiAsr,
                minuteOffset = prefs.prayerMinuteOffset
            )
            prayers.forEach { prayer ->
                if (prayer.key != "sunrise") {
                    AdhanScheduler.schedulePrayer(context, prayer, prefs.isAdhanEnabled(prayer.key))
                }
            }
        }
    }
}
