package com.ilham.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IlhamPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ilham_prefs", Context.MODE_PRIVATE)

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    var uiLanguage: String
        get() = prefs.getString("ui_language", "ar") ?: "ar"
        set(value) = prefs.edit().putString("ui_language", value).apply()

    var darkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", false)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var calculationMethodId: String
        get() = prefs.getString("calc_method", "MWL") ?: "MWL"
        set(value) = prefs.edit().putString("calc_method", value).apply()

    var hanafiAsr: Boolean
        get() = prefs.getBoolean("hanafi_asr", false)
        set(value) = prefs.edit().putBoolean("hanafi_asr", value).apply()

    var prayerMinuteOffset: Int
        get() = prefs.getInt("prayer_minute_offset", 0).coerceIn(-15, 15)
        set(value) = prefs.edit().putInt("prayer_minute_offset", value.coerceIn(-15, 15)).apply()

    var cityId: String
        get() = prefs.getString("selected_city", "algiers") ?: "algiers"
        set(value) = prefs.edit().putString("selected_city", value).apply()

    var reciterId: String
        get() = prefs.getString("selected_reciter", "ar.alafasy") ?: "ar.alafasy"
        set(value) = prefs.edit().putString("selected_reciter", value).apply()

    /** GPS auto-location for prayer times. Only ever enabled after the user
     *  grants the location permission from Settings; the last obtained fix is
     *  stored locally (as decimal strings) and reused until refreshed. */
    var useAutoLocation: Boolean
        get() = prefs.getBoolean("use_auto_location", false)
        set(value) = prefs.edit().putBoolean("use_auto_location", value).apply()

    var autoLatitude: String?
        get() = prefs.getString("auto_latitude", null)
        set(value) {
            val e = prefs.edit()
            if (value == null) e.remove("auto_latitude") else e.putString("auto_latitude", value)
            e.apply()
        }

    var autoLongitude: String?
        get() = prefs.getString("auto_longitude", null)
        set(value) {
            val e = prefs.edit()
            if (value == null) e.remove("auto_longitude") else e.putString("auto_longitude", value)
            e.apply()
        }

    /** True once the POST_NOTIFICATIONS prompt was shown, so MainActivity
     *  does not re-nag on every cold start / recreation. */
    var notificationPermissionAsked: Boolean
        get() = prefs.getBoolean("notification_permission_asked", false)
        set(value) = prefs.edit().putBoolean("notification_permission_asked", value).apply()

    var adhanVoiceId: String
        get() = prefs.getString("selected_adhan_voice", "makkah") ?: "makkah"
        set(value) = prefs.edit().putString("selected_adhan_voice", value).apply()

    var audioSpeed: Float
        get() = prefs.getFloat("audio_speed", 1.0f).coerceIn(0.75f, 1.5f)
        set(value) = prefs.edit().putFloat("audio_speed", value.coerceIn(0.75f, 1.5f)).apply()

    var quranFontSizeSp: Int
        get() = prefs.getInt("quran_font_size_sp", 19).coerceIn(14, 30)
        set(value) = prefs.edit().putInt("quran_font_size_sp", value.coerceIn(14, 30)).apply()

    var memorizationRepeatCount: Int
        get() = prefs.getInt("mem_repeat_count", 3)
        set(value) = prefs.edit().putInt("mem_repeat_count", value.coerceIn(1, 10)).apply()

    var lastSurahNumber: Int
        get() = prefs.getInt("last_surah_number", 1)
        set(value) = prefs.edit().putInt("last_surah_number", value.coerceIn(1, 114)).apply()

    var lifetimeTasbihCount: Int
        get() = prefs.getInt("lifetime_tasbih_count", 0)
        set(value) = prefs.edit().putInt("lifetime_tasbih_count", value.coerceAtLeast(0)).apply()

    // --- Smart Challenge Profile & Multi-Day Progress ---
    var ageGroupId: String
        get() = prefs.getString("user_age_group", AgeGroup.ADULT.id) ?: AgeGroup.ADULT.id
        set(value) = prefs.edit().putString("user_age_group", value).apply()

    var hasIncome: Boolean
        get() = prefs.getBoolean("user_has_income", true)
        set(value) = prefs.edit().putBoolean("user_has_income", value).apply()

    fun getCompletedChallengeIds(): Set<String> =
        prefs.getStringSet("completed_smart_challenges", emptySet())?.toSet() ?: emptySet()

    fun markChallengeCompleted(id: String) {
        val updated = getCompletedChallengeIds().toMutableSet().apply { add(id) }
        prefs.edit()
            .putStringSet("completed_smart_challenges", updated)
            .putInt("smart_total_completed", prefs.getInt("smart_total_completed", 0) + 1)
            .apply()
    }

    fun getTotalSmartChallengesCompleted(): Int =
        prefs.getInt("smart_total_completed", 0)

    fun getActiveChallenges(): List<ActiveChallengeProgress> {
        val raw = prefs.getString("active_smart_challenges", "[]") ?: "[]"
        val result = mutableListOf<ActiveChallengeProgress>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result.add(
                    ActiveChallengeProgress(
                        challengeId = o.getString("id"),
                        titleAr = o.getString("titleAr"),
                        titleEn = o.getString("titleEn"),
                        categoryNameAr = o.getString("categoryAr"),
                        durationDays = o.getInt("durationDays"),
                        completedDays = o.getInt("completedDays"),
                        lastLoggedDate = o.optString("lastLoggedDate", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun saveActiveChallenges(items: List<ActiveChallengeProgress>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.challengeId)
                    put("titleAr", item.titleAr)
                    put("titleEn", item.titleEn)
                    put("categoryAr", item.categoryNameAr)
                    put("durationDays", item.durationDays)
                    put("completedDays", item.completedDays)
                    put("lastLoggedDate", item.lastLoggedDate)
                }
            )
        }
        prefs.edit().putString("active_smart_challenges", arr.toString()).apply()
    }

    fun getBookmarks(): Set<String> =
        prefs.getStringSet("ayah_bookmarks", emptySet())?.toSet() ?: emptySet()

    fun toggleBookmark(surahNumber: Int, ayahInSurah: Int): Boolean {
        val key = "$surahNumber:$ayahInSurah"
        val current = getBookmarks().toMutableSet()
        val added = if (current.contains(key)) {
            current.remove(key)
            false
        } else {
            current.add(key)
            true
        }
        prefs.edit().putStringSet("ayah_bookmarks", current).apply()
        return added
    }

    fun isAdhanEnabled(prayerKey: String): Boolean =
        prefs.getBoolean("adhan_enabled_$prayerKey", prayerKey != "sunrise")

    fun setAdhanEnabled(prayerKey: String, enabled: Boolean) {
        prefs.edit().putBoolean("adhan_enabled_$prayerKey", enabled).apply()
    }

    private fun ensureDailyReset() {
        val today = todayKey()
        val lastDate = prefs.getString("daily_reset_date", null)
        if (lastDate != today) {
            val editor = prefs.edit()
            editor.putString("daily_reset_date", today)
            prefs.all.keys
                .filter { it.startsWith("dhikr_count_") }
                .forEach { editor.remove(it) }
            editor.putBoolean("challenge_daily_done", false)
            editor.apply()
        }
    }

    fun getDhikrCount(id: Int): Int {
        ensureDailyReset()
        return prefs.getInt("dhikr_count_$id", 0)
    }

    fun setDhikrCount(id: Int, count: Int) {
        ensureDailyReset()
        prefs.edit().putInt("dhikr_count_$id", count.coerceAtLeast(0)).apply()
    }

    fun isChallengeDone(challengeId: String): Boolean {
        ensureDailyReset()
        return prefs.getBoolean("challenge_${challengeId}_done", false)
    }

    fun setChallengeDone(challengeId: String, done: Boolean) {
        ensureDailyReset()
        val wasDone = prefs.getBoolean("challenge_${challengeId}_done", false)
        val editor = prefs.edit().putBoolean("challenge_${challengeId}_done", done)
        if (challengeId == "daily" && done && !wasDone) {
            editor.putInt("daily_streak", prefs.getInt("daily_streak", 0) + 1)
        } else if (challengeId == "daily" && !done && wasDone) {
            editor.putInt("daily_streak", (prefs.getInt("daily_streak", 0) - 1).coerceAtLeast(0))
        }
        editor.apply()
    }

    fun getDailyStreak(): Int = prefs.getInt("daily_streak", 0)
}
