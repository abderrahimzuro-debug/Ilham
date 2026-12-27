package com.ilham.app.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ilham.app.MainActivity
import com.ilham.app.data.AdhanVoices
import com.ilham.app.data.IlhamPreferences
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class AdhanService : Service() {
    companion object {
        const val CHANNEL_ID = "ilham_adhan_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.ilham.app.ACTION_START_ADHAN"
        const val ACTION_STOP = "com.ilham.app.ACTION_STOP_ADHAN"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    }

    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var isStopped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isStopped = true
            stopAdhan()
            stopSelf()
            return START_NOT_STICKY
        }

        isStopped = false
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        createNotificationChannel()

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("حان الآن موعد $prayerName")
            .setContentText("تطبيق إلهام — الأذان")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val voice = AdhanVoices.byId(IlhamPreferences(this).adhanVoiceId)
        playRealAdhan(voice.id, voice.url)
        return START_NOT_STICKY
    }

    private fun playRealAdhan(voiceId: String, remoteUrl: String) {
        Thread {
            val cacheDir = File(filesDir, "adhan_cache").apply { mkdirs() }
            val cachedFile = File(cacheDir, "adhan_$voiceId.mp3")

            if (!cachedFile.exists() || cachedFile.length() < 10_000L) {
                val tempFile = File(cacheDir, "adhan_${voiceId}.tmp")
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 15_000
                        instanceFollowRedirects = true
                    }
                    if (conn.responseCode == 200) {
                        conn.inputStream.use { input ->
                            tempFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (tempFile.length() > 10_000L) {
                            if (!tempFile.renameTo(cachedFile)) {
                                tempFile.delete()
                            }
                        } else {
                            tempFile.delete()
                        }
                    }
                } catch (_: Exception) {
                    tempFile.delete()
                } finally {
                    conn?.disconnect()
                }
            }

            if (isStopped) return@Thread

            if (cachedFile.exists() && cachedFile.length() > 10_000L) {
                playLocalFile(cachedFile)
            } else {
                // Stream directly if not yet cached, falling back to default alarm only if offline.
                playRemoteOrFallback(remoteUrl)
            }
        }.start()
    }

    private fun playLocalFile(file: File) {
        stopAdhan()
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ ->
                    playFallbackAlarm()
                    true
                }
                prepare()
                if (!isStopped) start()
            }
        } catch (_: Exception) {
            playFallbackAlarm()
        }
    }

    private fun playRemoteOrFallback(remoteUrl: String) {
        stopAdhan()
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(remoteUrl)
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ ->
                    playFallbackAlarm()
                    true
                }
                prepare()
                if (!isStopped) start()
            }
        } catch (_: Exception) {
            playFallbackAlarm()
        }
    }

    private fun playFallbackAlarm() {
        if (isStopped) return
        stopAdhan()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AdhanService, uri)
                setOnCompletionListener { stopSelf() }
                prepare()
                if (!isStopped) start()
            }
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun stopAdhan() {
        mediaPlayer?.let {
            try {
                if (it.isPlaying) it.stop()
                it.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        isStopped = true
        stopAdhan()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "الأذان ومواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }
}
