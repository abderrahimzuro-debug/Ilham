package com.ilham.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ilham.app.data.ComputedPrayerTime

object AdhanScheduler {
    fun schedulePrayer(context: Context, prayer: ComputedPrayerTime, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = prayer.key.hashCode()
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            putExtra(AdhanService.EXTRA_PRAYER_NAME, prayer.nameAr)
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
