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
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
