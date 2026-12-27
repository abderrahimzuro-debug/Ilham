package com.ilham.app.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class TrackedAyah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String
)

data class QuranPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isLoading: Boolean = false,
    val isFullSurahMode: Boolean = false,
    val surahNumber: Int = 0,
    val surahName: String = "",
    val totalAyahs: Int = 0,
    val currentAyahIndex: Int = -1,
    val currentAyahNumber: Int = 0,
    val activeWordIndex: Int = -1,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val reciterId: String = QuranPlaybackPreferences.DEFAULT_RECITER_ID,
    val errorMessage: String? = null
)

/**
 * App-wide Quran recitation controller providing:
 * 1. Reliable full-Surah sequential playback via verified ayah MP3 streams
 * 2. Real-time word-by-word tracking synced to MediaPlayer position/duration
 * 3. Background/lock-screen playback via QuranPlaybackService + WakeLock
 * 4. Automatic transition to the next Surah when the current Surah ends
 */
object QuranAudioController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(QuranPlaybackState())
    val state: StateFlow<QuranPlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var trackerJob: Job? = null
    private var currentQueue: List<TrackedAyah> = emptyList()
    private var currentWordWeights: DoubleArray = DoubleArray(0)
    private var appContextRef: Context? = null
    private var onSurahChangedListener: ((Int) -> Unit)? = null

    /**
     * Exact Hafs 'an 'Asim ayah counts for all 114 Surahs (sum = 6,236).
     */
    private val SURAH_AYAH_COUNTS = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    fun setOnSurahChangedListener(listener: ((Int) -> Unit)?) {
        onSurahChangedListener = listener
    }

    fun startGlobalAyah(surahNumber: Int): Int {
        var total = 1
        for (i in 0 until (surahNumber - 1).coerceIn(0, SURAH_AYAH_COUNTS.size)) {
            total += SURAH_AYAH_COUNTS[i]
        }
        return total
    }

    /**
     * Starts reciting a full Surah sequentially from [startIndex] (0-based)
     * with real-time word tracking, optional background service, and auto-next Surah.
     */
    fun playFullSurah(
        context: Context,
        surahNumber: Int,
        surahName: String,
        ayahs: List<TrackedAyah>,
        startIndex: Int = 0,
        reciterId: String? = null
    ) {
        if (ayahs.isEmpty()) return
        val appContext = context.applicationContext
        appContextRef = appContext

        val prefs = QuranPlaybackPreferences(appContext)
        val activeReciter = reciterId ?: prefs.getSelectedReciterId()
        val safeStart = startIndex.coerceIn(0, ayahs.lastIndex)

        currentQueue = ayahs
        _state.value = QuranPlaybackState(
            isLoading = true,
            isFullSurahMode = true,
            surahNumber = surahNumber,
            surahName = surahName,
            totalAyahs = ayahs.size,
            currentAyahIndex = safeStart,
            currentAyahNumber = ayahs[safeStart].numberInSurah,
            activeWordIndex = 0,
            reciterId = activeReciter
        )

        playQueueIndex(appContext, safeStart)
    }

    /**
     * Plays a single ayah while keeping word tracking active.
     */
    fun playSingleAyah(
        context: Context,
        surahNumber: Int,
        surahName: String,
        ayah: TrackedAyah,
        reciterId: String? = null
    ) {
        val appContext = context.applicationContext
        appContextRef = appContext

        val prefs = QuranPlaybackPreferences(appContext)
        val activeReciter = reciterId ?: prefs.getSelectedReciterId()

        currentQueue = listOf(ayah)
        _state.value = QuranPlaybackState(
            isLoading = true,
            isFullSurahMode = false,
            surahNumber = surahNumber,
            surahName = surahName,
            totalAyahs = 1,
            currentAyahIndex = 0,
            currentAyahNumber = ayah.numberInSurah,
            activeWordIndex = 0,
            reciterId = activeReciter
        )

        playQueueIndex(appContext, 0)
    }

    fun togglePlayPause(context: Context) {
        val player = mediaPlayer ?: return
        val current = _state.value
        val appContext = context.applicationContext
        val prefs = QuranPlaybackPreferences(appContext)

        if (current.isPlaying) {
            try {
                player.pause()
            } catch (_: Exception) {
            }
            stopWordTracker()
            _state.value = current.copy(isPlaying = false, isPaused = true)
            if (prefs.isKeepPlayingInBackgroundEnabled()) {
                QuranPlaybackService.startOrUpdate(
                    appContext,
                    current.surahName,
                    current.currentAyahNumber,
                    QuranPlaybackPreferences.getReciterDisplayName(current.reciterId),
                    isPlaying = false
                )
            }
        } else if (current.isPaused) {
            try {
                player.start()
            } catch (_: Exception) {
            }
            _state.value = current.copy(isPlaying = true, isPaused = false)
            startWordTracker(appContext)
            if (prefs.isKeepPlayingInBackgroundEnabled()) {
                QuranPlaybackService.startOrUpdate(
                    appContext,
                    current.surahName,
                    current.currentAyahNumber,
                    QuranPlaybackPreferences.getReciterDisplayName(current.reciterId),
                    isPlaying = true
                )
            }
        }
    }

    fun skipNextSurah(context: Context) {
        val appContext = context.applicationContext
        val currentSurah = _state.value.surahNumber
        if (currentSurah in 1..113) {
            loadAndPlayNextSurah(appContext, currentSurah + 1)
        } else {
            stop(appContext)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let { mp ->
                    mp.playbackParams = mp.playbackParams.setSpeed(clamped)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stop(context: Context) {
        stopWordTracker()
        releasePlayer()
        currentQueue = emptyList()
        currentWordWeights = DoubleArray(0)
        _state.value = QuranPlaybackState(reciterId = _state.value.reciterId)
        QuranPlaybackService.stop(context.applicationContext)
    }

    internal fun stopFromService() {
        stopWordTracker()
        releasePlayer()
        currentQueue = emptyList()
        currentWordWeights = DoubleArray(0)
        _state.value = QuranPlaybackState(reciterId = _state.value.reciterId)
    }

    private fun playQueueIndex(appContext: Context, index: Int) {
        if (index !in currentQueue.indices) {
            handleQueueFinished(appContext)
            return
        }

        val ayah = currentQueue[index]
        val words = QuranWordTracker.splitWords(ayah.text)
        currentWordWeights = QuranWordTracker.computeWordWeights(words)

        val prefs = QuranPlaybackPreferences(appContext)
        val reciterId = _state.value.reciterId
        val url = QuranPlaybackPreferences.buildAyahAudioUrl(reciterId, ayah.globalNumber)

        stopWordTracker()
        releasePlayer()

        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            isLoading = true,
            currentAyahIndex = index,
            currentAyahNumber = ayah.numberInSurah,
            activeWordIndex = 0,
            positionMs = 0,
            durationMs = 0,
            errorMessage = null
        )

        val mp = MediaPlayer()
        mediaPlayer = mp

        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            if (prefs.isKeepPlayingInBackgroundEnabled()) {
                mp.setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            }
            mp.setDataSource(url)
            mp.setOnPreparedListener { player ->
                val speed = prefs.getPlaybackSpeed()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                    try {
                        player.playbackParams = player.playbackParams.setSpeed(speed)
                    } catch (_: Exception) {
                    }
                }
                player.start()
                val dur = try {
                    player.duration
                } catch (_: Exception) {
                    0
                }
                _state.value = _state.value.copy(
                    isPlaying = true,
                    isPaused = false,
                    isLoading = false,
                    durationMs = dur,
                    errorMessage = null
                )
                startWordTracker(appContext)
                if (prefs.isKeepPlayingInBackgroundEnabled()) {
                    QuranPlaybackService.startOrUpdate(
                        appContext,
                        _state.value.surahName,
                        ayah.numberInSurah,
                        QuranPlaybackPreferences.getReciterDisplayName(reciterId),
                        isPlaying = true
                    )
                }
            }
            mp.setOnCompletionListener {
                if (_state.value.isFullSurahMode && index + 1 < currentQueue.size) {
                    playQueueIndex(appContext, index + 1)
                } else {
                    handleQueueFinished(appContext)
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                stopWordTracker()
                releasePlayer()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isPaused = false,
                    isLoading = false,
                    errorMessage = "تعذر تشغيل الصوت. تحقق من اتصال الإنترنت ثم أعد المحاولة."
                )
                QuranPlaybackService.stop(appContext)
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            stopWordTracker()
            releasePlayer()
            _state.value = _state.value.copy(
                isPlaying = false,
                isPaused = false,
                isLoading = false,
                errorMessage = "تعذر تحميل ملف التلاوة."
            )
            QuranPlaybackService.stop(appContext)
        }
    }

    private fun handleQueueFinished(appContext: Context) {
        val current = _state.value
        val prefs = QuranPlaybackPreferences(appContext)
        if (current.isFullSurahMode &&
            prefs.isAutoNextSurahEnabled() &&
            current.surahNumber in 1..113
        ) {
            loadAndPlayNextSurah(appContext, current.surahNumber + 1)
        } else {
            stop(appContext)
        }
    }

    private fun loadAndPlayNextSurah(appContext: Context, nextSurahNumber: Int) {
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            isLoading = true,
            errorMessage = null
        )

        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                fetchSurahWithCache(appContext, nextSurahNumber)
            }
            if (loaded != null && loaded.second.isNotEmpty()) {
                val (nextSurahName, ayahs) = loaded
                onSurahChangedListener?.invoke(nextSurahNumber)
                playFullSurah(
                    context = appContext,
                    surahNumber = nextSurahNumber,
                    surahName = nextSurahName,
                    ayahs = ayahs,
                    startIndex = 0,
                    reciterId = _state.value.reciterId
                )
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "تعذر الانتقال إلى السورة التالية تلقائياً."
                )
                QuranPlaybackService.stop(appContext)
            }
        }
    }

    private fun fetchSurahWithCache(
        context: Context,
        surahNumber: Int
    ): Pair<String, List<TrackedAyah>>? {
        return try {
            val cacheDir = File(context.filesDir, "quran_cache").apply { mkdirs() }
            val cacheFile = File(cacheDir, "surah_$surahNumber.json")

            val jsonBody = if (cacheFile.exists() && cacheFile.length() > 100L) {
                cacheFile.readText(Charsets.UTF_8)
            } else {
                val url = URL("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    requestMethod = "GET"
                }
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                conn.disconnect()
                cacheFile.writeText(text, Charsets.UTF_8)
                text
            }

            val data = JSONObject(jsonBody).getJSONObject("data")
            val name = data.optString("name", "سورة $surahNumber")
            val ayahsArray = data.getJSONArray("ayahs")
            val startGlobal = startGlobalAyah(surahNumber)
            val result = ArrayList<TrackedAyah>(ayahsArray.length())

            for (i in 0 until ayahsArray.length()) {
                val item = ayahsArray.getJSONObject(i)
                val numberInSurah = item.optInt("numberInSurah", i + 1)
                val globalNumber = item.optInt("number", startGlobal + i)
                var text = item.optString("text", "").trim()
                if (i == 0 && surahNumber != 1 && surahNumber != 9) {
                    text = stripLeadingBismillah(text)
                }
                result.add(TrackedAyah(numberInSurah, globalNumber, text))
            }
            name to result
        } catch (_: Exception) {
            null
        }
    }

    private fun stripLeadingBismillah(text: String): String {
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
            "بسم الله الرحمن الرحيم"
        )
        var cleaned = text.trim()
        for (prefix in prefixes) {
            if (cleaned.startsWith(prefix)) {
                cleaned = cleaned.removePrefix(prefix).trim()
                break
            }
        }
        return cleaned
    }

    private fun startWordTracker(appContext: Context) {
        stopWordTracker()
        val prefs = QuranPlaybackPreferences(appContext)
        trackerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                try {
                    if (mp.isPlaying) {
                        val pos = mp.currentPosition
                        val dur = mp.duration
                        val wordIdx = if (prefs.isWordTrackingEnabled()) {
                            QuranWordTracker.getActiveWordIndex(currentWordWeights, pos, dur)
                        } else {
                            -1
                        }
                        val current = _state.value
                        if (wordIdx != current.activeWordIndex || pos != current.positionMs) {
                            _state.value = current.copy(
                                positionMs = pos,
                                durationMs = dur,
                                activeWordIndex = wordIdx
                            )
                        }
                    }
                } catch (_: Exception) {
                    break
                }
                delay(80L)
            }
        }
    }

    private fun stopWordTracker() {
        trackerJob?.cancel()
        trackerJob = null
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.reset()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
