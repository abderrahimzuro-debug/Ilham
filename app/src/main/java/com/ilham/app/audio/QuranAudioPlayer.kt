package com.ilham.app.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import com.ilham.app.data.QuranContentRepository

class QuranAudioPlayer {
    private var player: MediaPlayer? = null
    private var currentRepeatLeft: Int = 0

    fun playUrl(
        url: String,
        repeatTimes: Int = 1,
        speed: Float = 1.0f,
        onStateChanged: (Boolean) -> Unit,
        onFinished: (() -> Unit)? = null,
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
                setOnPreparedListener { mp ->
                    try {
                        mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.0f))
                    } catch (_: Exception) {
                    }
                    mp.start()
                    onStateChanged(true)
                }
                setOnCompletionListener { mp ->
                    if (currentRepeatLeft > 0) {
                        currentRepeatLeft -= 1
                        mp.seekTo(0)
                        mp.start()
                    } else {
                        onStateChanged(false)
                        onFinished?.invoke()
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
        speed: Float = 1.0f,
        onStateChanged: (Boolean) -> Unit,
        onFinished: (() -> Unit)? = null,
        onError: (String) -> Unit
    ) {
        playUrl(
            url = QuranContentRepository.ayahAudioUrl(reciterId, globalAyahNumber),
            repeatTimes = repeatTimes,
            speed = speed,
            onStateChanged = onStateChanged,
            onFinished = onFinished,
            onError = onError
        )
    }

    fun playSurah(
        reciterId: String,
        surahNumber: Int,
        speed: Float = 1.0f,
        onStateChanged: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        playUrl(
            url = QuranContentRepository.surahAudioUrl(reciterId, surahNumber),
            repeatTimes = 1,
            speed = speed,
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
