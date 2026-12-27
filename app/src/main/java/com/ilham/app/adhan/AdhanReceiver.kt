package com.ilham.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(AdhanService.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val serviceIntent = Intent(context, AdhanService::class.java).apply {
            action = AdhanService.ACTION_START
            putExtra(AdhanService.EXTRA_PRAYER_NAME, prayerName)
        }
        // Re-arm in finally so the next occurrence is scheduled even if
        // starting the foreground service fails.
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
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
}
