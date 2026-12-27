package com.ilham.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.ilham.app.data.ComputedPrayerTime
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.PrayerLocationResolver
import com.ilham.app.data.PrayerTimesCalculator
import java.util.Calendar

object AdhanScheduler {
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"

    fun schedulePrayer(context: Context, prayer: ComputedPrayerTime, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = prayer.key.hashCode()
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            putExtra(AdhanService.EXTRA_PRAYER_NAME, prayer.nameAr)
            putExtra(EXTRA_PRAYER_KEY, prayer.key)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled || prayer.key == "sunrise") {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAt = if (prayer.timeMillis > System.currentTimeMillis()) {
            prayer.timeMillis
        } else {
            prayer.timeMillis + 86_400_000L
        }

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun prayersFor(context: Context, nowMillis: Long): List<ComputedPrayerTime> {
        val prefs = IlhamPreferences(context)
        // Same resolution as the UI: GPS fix when auto-location is on,
        // otherwise the selected city in its own time zone.
        val location = PrayerLocationResolver.resolve(prefs)
        return PrayerTimesCalculator.calculateToday(
            latitude = location.latitude,
            longitude = location.longitude,
            methodId = prefs.calculationMethodId,
            hanafiAsr = prefs.hanafiAsr,
            minuteOffset = prefs.prayerMinuteOffset,
            nowMillis = nowMillis,
            timeZoneId = location.timeZoneId
        )
    }

    fun scheduleUpcomingOccurrence(context: Context, prayerKey: String) {
        scheduleUpcomingOccurrence(context, prayerKey, System.currentTimeMillis())
    }

    private fun scheduleUpcomingOccurrence(context: Context, prayerKey: String, now: Long) {
        val today = prayersFor(context, now).firstOrNull { it.key == prayerKey } ?: return

        val candidate = if (today.timeMillis > now) {
            today
        } else {
            val tomorrowMillis = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            prayersFor(context, tomorrowMillis).firstOrNull { it.key == prayerKey } ?: return
        }

        schedulePrayer(context, candidate, IlhamPreferences(context).isAdhanEnabled(prayerKey))
    }

    /**
     * Fallback for alarms armed before the prayer-key extra existed: the old
     * intent carries only the Arabic prayer name, so resolve the key from it
     * and re-arm under the new intent instead of breaking the chain.
     */
    fun scheduleUpcomingOccurrenceForName(context: Context, prayerNameAr: String) {
        val now = System.currentTimeMillis()
        val prayerKey = prayersFor(context, now)
            .firstOrNull { it.nameAr == prayerNameAr }?.key ?: return
        scheduleUpcomingOccurrence(context, prayerKey, now)
    }

    fun scheduleAllUpcoming(context: Context) {
        val now = System.currentTimeMillis()
        prayersFor(context, now)
            .filter { it.key != "sunrise" }
            .forEach { scheduleUpcomingOccurrence(context, it.key, now) }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun triggerTestAdhan(context: Context, prayerName: String = "اختبار الأذان") {
        val intent = Intent(context, AdhanService::class.java).apply {
            action = AdhanService.ACTION_START
            putExtra(AdhanService.EXTRA_PRAYER_NAME, prayerName)
        }
        context.startForegroundService(intent)
    }

    fun stopAdhan(context: Context) {
        val intent = Intent(context, AdhanService::class.java).apply {
            action = AdhanService.ACTION_STOP
        }
        context.startService(intent)
    }
}
