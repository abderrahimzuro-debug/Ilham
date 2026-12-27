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
    val nameEn: String
)

object QuranContentRepository {
    val reciters = listOf(
        ReciterInfo("ar.alafasy", "مشاري راشد العفاسي", "Mishary Alafasy"),
        ReciterInfo("ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary"),
        ReciterInfo("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit (Murattal)"),
        ReciterInfo("ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi")
    )

    fun reciterById(id: String): ReciterInfo =
        reciters.firstOrNull { it.id == id } ?: reciters.first()

    fun globalAyahNumber(surahNumber: Int, ayahInSurah: Int): Int {
        val before = QuranCatalog.allSurahs
            .takeWhile { it.number < surahNumber }
            .sumOf { it.ayahCount }
        return before + ayahInSurah
    }

    fun surahAudioUrl(reciterId: String, surahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio-surah/128/$reciterId/$surahNumber.mp3"

    fun ayahAudioUrl(reciterId: String, globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/128/$reciterId/$globalAyahNumber.mp3"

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
                        list.add(
                            QuranAyah(
                                numberInSurah = obj.getInt("numberInSurah"),
                                globalNumber = obj.getInt("number"),
                                text = obj.getString("text")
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
                    QuranAyah(
                        numberInSurah = idx + 1,
                        globalNumber = globalAyahNumber(surahNumber, idx + 1),
                        text = txt
                    )
                }
                return@withContext Result.success(mapped)
            }

            Result.failure(Exception("Offline"))
        }
}
