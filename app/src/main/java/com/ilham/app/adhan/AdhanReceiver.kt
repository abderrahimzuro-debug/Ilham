package com.ilham.app.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ilham.app.MainActivity

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(AdhanService.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val serviceIntent = Intent(context, AdhanService::class.java).apply {
            action = AdhanService.ACTION_START
            putExtra(AdhanService.EXTRA_PRAYER_NAME, prayerName)
        }
        // Start the foreground adhan service; if the platform refuses a
        // background FGS start (Android 12+ when the exact-alarm exemption
        // does not apply), fall back to a high-priority alarm-sound
        // notification instead of letting the exception crash the process
        // at prayer time. The next alarm is re-armed in `finally` either way.
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: Exception) {
            playFallbackAlert(context, prayerName)
        } finally {
            val prayerKey = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_KEY)
            if (prayerKey != null) {
                AdhanScheduler.scheduleUpcomingOccurrence(context, prayerKey)
            } else {
                // Alarm armed before the key extra existed: resolve by name.
                AdhanScheduler.scheduleUpcomingOccurrenceForName(context, prayerName)
            }
        }
    }

    /** Plays the default alarm sound through a high-priority notification
     *  channel, so the sound is produced by the system even if this process
     *  is torn down right after onReceive returns. */
    private fun playFallbackAlert(context: Context, prayerName: String) {
        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val channel = NotificationChannel(
                FALLBACK_CHANNEL_ID,
                "تنبيه الأذان (احتياطي)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "يُستخدم عندما يتعذر بدء خدمة الأذان من الخلفية"
                setSound(
                    alarmUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            notificationManager.createNotificationChannel(channel)

            val openAppIntent = android.app.PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, FALLBACK_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان الآن موعد $prayerName")
                .setContentText("تطبيق إلهام — الأذان")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent)
                .build()
            notificationManager.notify(FALLBACK_NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Nothing else sensible to do; the alarm chain is already re-armed.
        }
    }

    private companion object {
        const val FALLBACK_CHANNEL_ID = "ilham_adhan_fallback_channel"
        const val FALLBACK_NOTIFICATION_ID = 1002
    }
}
