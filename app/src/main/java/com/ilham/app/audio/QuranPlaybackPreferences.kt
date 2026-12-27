package com.ilham.app.audio

import android.content.Context
import android.content.SharedPreferences

/**
 * Dedicated SharedPreferences store for Quran recitation playback behavior:
 * - Background/lock-screen playback via ForegroundService + WakeLock
 * - Auto-advance to the next Surah when the current Surah completes
 * - Word-by-word highlighting during recitation
 */
class QuranPlaybackPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isKeepPlayingInBackgroundEnabled(): Boolean =
        prefs.getBoolean(KEY_KEEP_PLAYING_IN_BACKGROUND, true)

    fun setKeepPlayingInBackgroundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_PLAYING_IN_BACKGROUND, enabled).apply()
    }

    fun isAutoNextSurahEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_NEXT_SURAH, true)

    fun setAutoNextSurahEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_NEXT_SURAH, enabled).apply()
    }

    fun isWordTrackingEnabled(): Boolean =
        prefs.getBoolean(KEY_WORD_TRACKING_ENABLED, true)

    fun setWordTrackingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WORD_TRACKING_ENABLED, enabled).apply()
    }

    fun getSelectedReciterId(): String =
        prefs.getString(KEY_RECITER_ID, DEFAULT_RECITER_ID) ?: DEFAULT_RECITER_ID

    fun setSelectedReciterId(reciterId: String) {
        prefs.edit().putString(KEY_RECITER_ID, reciterId).apply()
    }

    fun getPlaybackSpeed(): Float =
        prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f).coerceIn(0.5f, 2.0f)

    fun setPlaybackSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_PLAYBACK_SPEED, speed.coerceIn(0.5f, 2.0f)).apply()
    }

    companion object {
        private const val PREFS_NAME = "ilham_playback_prefs"
        private const val KEY_KEEP_PLAYING_IN_BACKGROUND = "keep_playing_in_background"
        private const val KEY_AUTO_NEXT_SURAH = "auto_next_surah"
        private const val KEY_WORD_TRACKING_ENABLED = "word_tracking_enabled"
        private const val KEY_RECITER_ID = "reciter_id"
        private const val KEY_PLAYBACK_SPEED = "playback_speed"
        const val DEFAULT_RECITER_ID = "ar.alafasy"

        /**
         * Returns the verified Al Quran Cloud CDN ayah bitrate for each reciter.
         * Abdul Basit Murattal serves ayah MP3s at 64 kbps on cdn.islamic.network.
         */
        fun getReciterAyahBitrate(reciterId: String): Int = when (reciterId) {
            "ar.abdulbasitmurattal" -> 64
            else -> 128
        }

        fun getReciterDisplayName(reciterId: String): String = when (reciterId) {
            "ar.alafasy" -> "مشاري راشد العفاسي"
            "ar.husary" -> "محمود خليل الحصري"
            "ar.minshawi" -> "محمد صديق المنشاوي"
            "ar.abdulbasitmurattal" -> "عبد الباسط عبد الصمد"
            else -> "مشاري راشد العفاسي"
        }

        fun buildAyahAudioUrl(reciterId: String, globalAyahNumber: Int): String {
            val bitrate = getReciterAyahBitrate(reciterId)
            return "https://cdn.islamic.network/quran/audio/$bitrate/$reciterId/$globalAyahNumber.mp3"
        }
    }
}
