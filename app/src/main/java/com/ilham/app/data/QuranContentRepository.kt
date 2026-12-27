package com.ilham.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class QuranAyah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val ayahBitrate: Int,
    val surahEdition: String,
    val surahBitrate: Int
)

object QuranContentRepository {
    // Verified bitrates & editions per Al Quran Cloud / Islamic Network CDN docs.
    val reciters = listOf(
        ReciterInfo("ar.alafasy", "مشاري راشد العفاسي", "Mishary Alafasy", 128, "ar.alafasy", 128),
        ReciterInfo("ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", 128, "ar.husary", 128),
        ReciterInfo("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit (Murattal)", 64, "ar.abdulbasit", 192),
        ReciterInfo("ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi", 128, "ar.minshawi", 128)
    )

    fun reciterById(id: String): ReciterInfo =
        reciters.firstOrNull { it.id == id } ?: reciters.first()

    fun globalAyahNumber(surahNumber: Int, ayahInSurah: Int): Int {
        val before = QuranCatalog.allSurahs
            .takeWhile { it.number < surahNumber }
            .sumOf { it.ayahCount }
        return before + ayahInSurah
    }

    fun surahAudioUrl(reciterId: String, surahNumber: Int): String {
        val reciter = reciterById(reciterId)
        return "https://cdn.islamic.network/quran/audio-surah/${reciter.surahBitrate}/${reciter.surahEdition}/$surahNumber.mp3"
    }

    fun ayahAudioUrl(reciterId: String, globalAyahNumber: Int): String {
        val reciter = reciterById(reciterId)
        return "https://cdn.islamic.network/quran/audio/${reciter.ayahBitrate}/${reciter.id}/$globalAyahNumber.mp3"
    }

    private val bismillahPrefixRegex = Regex(
        "^\\uFEFF?ب[\\u064B-\\u065F\\u0670]*س[\\u064B-\\u065F\\u0670]*م[\\u064B-\\u065F\\u0670]*\\s+" +
            "[\\u0671ا][\\u064B-\\u065F\\u0670]*ل[\\u064B-\\u065F\\u0670]*ل[\\u064B-\\u065F\\u0670]*ه[\\u064B-\\u065F\\u0670]*\\s+" +
            "[\\u0671ا][\\u064B-\\u065F\\u0670]*ل[\\u064B-\\u065F\\u0670]*ر[\\u064B-\\u065F\\u0670]*ح[\\u064B-\\u065F\\u0670]*م[\\u064B-\\u065F\\u0670]*ن[\\u064B-\\u065F\\u0670]*\\s+" +
            "[\\u0671ا][\\u064B-\\u065F\\u0670]*ل[\\u064B-\\u065F\\u0670]*ر[\\u064B-\\u065F\\u0670]*ح[\\u064B-\\u065F\\u0670]*ي[\\u064B-\\u065F\\u0670]*م[\\u064B-\\u065F\\u0670]*\\s*"
    )

    fun stripLeadingBismillah(surahNumber: Int, ayahInSurah: Int, text: String): String {
        if (surahNumber == 1 || surahNumber == 9 || ayahInSurah != 1) return text
        val cleaned = text.replaceFirst(bismillahPrefixRegex, "").trim()
        return if (cleaned.isNotEmpty()) cleaned else text
    }

    suspend fun loadSurahAyahs(context: Context, surahNumber: Int): Result<List<QuranAyah>> =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.filesDir, "quran_cache").apply { mkdirs() }
            val cacheFile = File(cacheDir, "surah_$surahNumber.json")

            val rawJson = if (cacheFile.exists() && cacheFile.length() > 20L) {
                cacheFile.readText(Charsets.UTF_8)
            } else {
                try {
                    val conn = (URL("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                        .openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 15_000
                        requestMethod = "GET"
                    }
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        cacheFile.writeText(body, Charsets.UTF_8)
                        body
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }
            }

            if (rawJson != null) {
                try {
                    val root = JSONObject(rawJson)
                    val ayahsArray = root.getJSONObject("data").getJSONArray("ayahs")
                    val list = ArrayList<QuranAyah>(ayahsArray.length())
                    for (i in 0 until ayahsArray.length()) {
                        val obj = ayahsArray.getJSONObject(i)
                        val numInSurah = obj.getInt("numberInSurah")
                        val rawText = obj.getString("text")
                        list.add(
                            QuranAyah(
                                numberInSurah = numInSurah,
                                globalNumber = obj.getInt("number"),
                                text = stripLeadingBismillah(surahNumber, numInSurah, rawText)
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        return@withContext Result.success(list)
                    }
                } catch (_: Exception) {
                    cacheFile.delete()
                }
            }

            val fallback = QuranCatalog.sampleAyahs[surahNumber]
            if (fallback != null) {
                val parts = fallback.split("۝").map { it.trim() }.filter { it.isNotEmpty() }
                val mapped = parts.mapIndexed { idx, txt ->
                    val numInSurah = idx + 1
                    QuranAyah(
                        numberInSurah = numInSurah,
                        globalNumber = globalAyahNumber(surahNumber, numInSurah),
                        text = stripLeadingBismillah(surahNumber, numInSurah, txt)
                    )
                }
                return@withContext Result.success(mapped)
            }

            Result.failure(Exception("Offline"))
        }
}
