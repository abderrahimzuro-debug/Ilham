package com.ilham.app.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.ilham.app.data.QuranContentRepository

class QuranAudioPlayer {
    private var player: MediaPlayer? = null
    private var currentRepeatLeft: Int = 0

    fun playUrl(
        url: String,
        repeatTimes: Int = 1,
        onStateChanged: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        currentRepeatLeft = (repeatTimes - 1).coerceAtLeast(0)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener {
                    it.start()
                    onStateChanged(true)
                }
                setOnCompletionListener { mp ->
                    if (currentRepeatLeft > 0) {
                        currentRepeatLeft -= 1
                        mp.seekTo(0)
                        mp.start()
                    } else {
                        onStateChanged(false)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    onStateChanged(false)
                    onError("تعذر تشغيل التلاوة — تحقق من الاتصال بالإنترنت")
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            onStateChanged(false)
            onError("تعذر تشغيل التلاوة — تحقق من الاتصال بالإنترنت")
        }
    }

    fun playAyah(
        reciterId: String,
        globalAyahNumber: Int,
        repeatTimes: Int,
        onStateChanged: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        playUrl(
            url = QuranContentRepository.ayahAudioUrl(reciterId, globalAyahNumber),
            repeatTimes = repeatTimes,
            onStateChanged = onStateChanged,
            onError = onError
        )
    }

    fun playSurah(
        reciterId: String,
        surahNumber: Int,
        onStateChanged: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        playUrl(
            url = QuranContentRepository.surahAudioUrl(reciterId, surahNumber),
            repeatTimes = 1,
            onStateChanged = onStateChanged,
            onError = onError
        )
    }

    fun stop() {
        currentRepeatLeft = 0
        player?.let {
            try {
                if (it.isPlaying) it.stop()
                it.release()
            } catch (_: Exception) {
            }
        }
        player = null
    }
}
