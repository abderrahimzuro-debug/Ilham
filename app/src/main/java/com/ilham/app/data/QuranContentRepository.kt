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
        require(surahNumber in 1..114) { "surahNumber out of range: $surahNumber" }
        val surah = QuranCatalog.allSurahs[surahNumber - 1]
        require(ayahInSurah in 1..surah.ayahCount) {
            "ayahInSurah $ayahInSurah out of range for surah $surahNumber (${surah.ayahCount} ayahs)"
        }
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

    private fun parseApiResponse(surahNumber: Int, jsonText: String): List<QuranAyah>? {
        return try {
            val ayahsArray = JSONObject(jsonText).getJSONObject("data").getJSONArray("ayahs")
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
            list.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    // Bundled asset format (assets/quran/ar/<surah>.json): { verses: [{id, text}, ...] }
    private fun parseAssetResponse(surahNumber: Int, jsonText: String): List<QuranAyah>? {
        return try {
            val versesArray = JSONObject(jsonText).getJSONArray("verses")
            val list = ArrayList<QuranAyah>(versesArray.length())
            for (i in 0 until versesArray.length()) {
                val obj = versesArray.getJSONObject(i)
                val numInSurah = obj.getInt("id")
                val rawText = obj.getString("text")
                list.add(
                    QuranAyah(
                        numberInSurah = numInSurah,
                        globalNumber = globalAyahNumber(surahNumber, numInSurah),
                        text = stripLeadingBismillah(surahNumber, numInSurah, rawText)
                    )
                )
            }
            list.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchSurahJson(surahNumber: Int): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun writeCacheAtomically(cacheFile: File, body: String) {
        try {
            val tempFile = File(cacheFile.parentFile, cacheFile.name + ".tmp")
            tempFile.writeText(body, Charsets.UTF_8)
            if (!tempFile.renameTo(cacheFile)) {
                cacheFile.delete()
                if (!tempFile.renameTo(cacheFile)) {
                    tempFile.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun loadSurahAyahs(context: Context, surahNumber: Int): Result<List<QuranAyah>> =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.filesDir, "quran_cache").apply { mkdirs() }
            val cacheFile = File(cacheDir, "surah_$surahNumber.json")

            // 1. Bundled asset: full Arabic text shipped with the app, so the
            // Mushaf works offline on first launch and after restarts.
            val assetJson = try {
                context.assets.open("quran/ar/$surahNumber.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
            if (assetJson != null) {
                parseAssetResponse(surahNumber, assetJson)?.let {
                    return@withContext Result.success(it)
                }
            }

            // 2. On-disk cache from a previous download (persists restarts).
            // A corrupt cache is discarded and refetched below, never trusted.
            if (cacheFile.exists() && cacheFile.length() > 20L) {
                val cachedText = try {
                    cacheFile.readText(Charsets.UTF_8)
                } catch (_: Exception) {
                    null
                }
                val cached = cachedText?.let { parseApiResponse(surahNumber, it) }
                if (cached != null) {
                    return@withContext Result.success(cached)
                }
                cacheFile.delete()
            }

            // 3. Network: parse first, only then cache (atomically via temp file).
            val body = fetchSurahJson(surahNumber)
            if (body != null) {
                val parsed = parseApiResponse(surahNumber, body)
                if (parsed != null) {
                    writeCacheAtomically(cacheFile, body)
                    return@withContext Result.success(parsed)
                }
            }

            // 4. Last-resort built-in samples (Surahs 1, 112, 113, 114 only).
            // Their first ۝-part is the Bismillah header except for Al-Fatihah,
            // where the Bismillah is ayah 1 itself.
            val fallback = QuranCatalog.sampleAyahs[surahNumber]
            if (fallback != null) {
                val allParts = fallback.split("۝").map { it.trim() }.filter { it.isNotEmpty() }
                val parts = if (surahNumber == 1 || surahNumber == 9) allParts else allParts.drop(1)
                if (parts.isNotEmpty()) {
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
            }

            Result.failure(Exception("Offline"))
        }
}
