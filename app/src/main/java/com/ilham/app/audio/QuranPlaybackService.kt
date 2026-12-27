package com.ilham.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

/**
 * Foreground service that keeps Quran recitation alive when the screen turns off
 * or the user leaves the app. Compatible with Android 10 (API 29) through Android 15+.
 */
class QuranPlaybackService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> {
                QuranAudioController.togglePlayPause(applicationContext)
            }
            ACTION_NEXT_SURAH -> {
                QuranAudioController.skipNextSurah(applicationContext)
            }
            ACTION_STOP -> {
                releaseWakeLock()
                stopForegroundCompat()
                QuranAudioController.stopFromService()
                stopSelf()
            }
            else -> {
                val surahName = intent?.getStringExtra(EXTRA_SURAH_NAME) ?: "القرآن الكريم"
                val ayahNumber = intent?.getIntExtra(EXTRA_AYAH_NUMBER, 1) ?: 1
                val reciterName = intent?.getStringExtra(EXTRA_RECITER_NAME) ?: ""
                val isPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true

                if (isPlaying) {
                    acquireWakeLock()
                } else {
                    releaseWakeLock()
                }

                val notification = buildNotification(surahName, ayahNumber, reciterName, isPlaying)
                startForegroundCompat(notification)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Ilham:QuranRecitationWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L) // Safety ceiling: 60 minutes per active hold
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تلاوة القرآن الكريم",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار مستمر لإبقاء التلاوة تعمل عند إغلاق الشاشة"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        surahName: String,
        ayahNumber: Int,
        reciterName: String,
        isPlaying: Boolean
    ): Notification {
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openAppIntent = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, pendingFlags)
        }

        val toggleIntent = Intent(this, QuranPlaybackService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePending = PendingIntent.getService(this, 1, toggleIntent, pendingFlags)

        val nextIntent = Intent(this, QuranPlaybackService::class.java).apply {
            action = ACTION_NEXT_SURAH
        }
        val nextPending = PendingIntent.getService(this, 2, nextIntent, pendingFlags)

        val stopIntent = Intent(this, QuranPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(this, 3, stopIntent, pendingFlags)

        val subtitle = buildString {
            append("الآية ")
            append(ayahNumber)
            if (reciterName.isNotBlank()) {
                append(" • ")
                append(reciterName)
            }
        }

        val toggleIcon = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val toggleLabel = if (isPlaying) "إيقاف مؤقت" else "استئناف"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setContentTitle(surahName)
            .setContentText(subtitle)
            .setSmallIcon(toggleIcon)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(
                Notification.Action.Builder(toggleIcon, toggleLabel, togglePending).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "السورة التالية",
                    nextPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "إيقاف",
                    stopPending
                ).build()
            )

        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "ilham_quran_playback"
        private const val NOTIFICATION_ID = 4201
        private const val ACTION_START_OR_UPDATE = "com.ilham.app.action.QURAN_START_UPDATE"
        private const val ACTION_TOGGLE_PAUSE = "com.ilham.app.action.QURAN_TOGGLE_PAUSE"
        private const val ACTION_NEXT_SURAH = "com.ilham.app.action.QURAN_NEXT_SURAH"
        private const val ACTION_STOP = "com.ilham.app.action.QURAN_STOP"
        private const val EXTRA_SURAH_NAME = "surah_name"
        private const val EXTRA_AYAH_NUMBER = "ayah_number"
        private const val EXTRA_RECITER_NAME = "reciter_name"
        private const val EXTRA_IS_PLAYING = "is_playing"

        fun startOrUpdate(
            context: Context,
            surahName: String,
            ayahNumber: Int,
            reciterName: String,
            isPlaying: Boolean
        ) {
            val intent = Intent(context, QuranPlaybackService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_SURAH_NAME, surahName)
                putExtra(EXTRA_AYAH_NUMBER, ayahNumber)
                putExtra(EXTRA_RECITER_NAME, reciterName)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, QuranPlaybackService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
