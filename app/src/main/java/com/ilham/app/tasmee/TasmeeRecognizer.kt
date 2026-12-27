package com.ilham.app.tasmee

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class TasmeeRecognizer(
    private val context: Context,
    private val onResult: (text: String, isFinal: Boolean) -> Unit,
    private val onErrorMessage: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var keepListening = false
    private var lastPartialText = ""

    /** Consecutive non-silence recognizer errors since the last successful
     *  session; drives exponential backoff and the give-up threshold. */
    private var consecutiveErrors = 0

    private val handler = Handler(Looper.getMainLooper())
    private val restartRunnable = Runnable {
        if (keepListening) beginSession()
    }

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onErrorMessage("خدمة التعرف على الصوت غير متوفرة على هذا الجهاز.")
            return
        }
        keepListening = true
        consecutiveErrors = 0
        lastPartialText = ""
        ensureRecognizer()
        beginSession()
    }

    fun stop() {
        keepListening = false
        handler.removeCallbacks(restartRunnable)
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        onListeningChanged(false)
    }

    fun release() {
        stop()
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    /** Schedules the next continuous-listening session after [delayMs],
     *  replacing any restart that is already pending. */
    private fun scheduleRestart(delayMs: Long) {
        handler.removeCallbacks(restartRunnable)
        handler.postDelayed(restartRunnable, delayMs)
    }

    /** 300ms, 600ms, 1.2s, 2.4s, then capped at 3s. */
    private fun backoffMs(consecutive: Int): Long {
        var delay = BASE_RETRY_MS
        repeat((consecutive - 1).coerceIn(0, 4)) {
            delay = (delay * 2).coerceAtMost(MAX_RETRY_MS)
        }
        return delay
    }

    private fun onOtherError() {
        consecutiveErrors++
        if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
            keepListening = false
            handler.removeCallbacks(restartRunnable)
            onListeningChanged(false)
            onErrorMessage("تعذّر بدء التعرف الصوتي بشكل متكرر. أوقف ثم أعد المحاولة، أو تحقق من خدمات الصوت على الجهاز.")
        } else {
            scheduleRestart(backoffMs(consecutiveErrors))
        }
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    consecutiveErrors = 0
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    if (!keepListening) onListeningChanged(false)
                }

                override fun onError(error: Int) {
                    if (!keepListening) {
                        onListeningChanged(false)
                        return
                    }
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            // Ordinary silence between utterances: restart the
                            // continuous session after a short pause (not an
                            // error worth backing off for, but never tight-loop).
                            scheduleRestart(BASE_RETRY_MS)
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            keepListening = false
                            handler.removeCallbacks(restartRunnable)
                            onListeningChanged(false)
                            onErrorMessage("يرجى السماح بصلاحية الميكروفون للتسميع.")
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            keepListening = false
                            handler.removeCallbacks(restartRunnable)
                            onListeningChanged(false)
                            onErrorMessage("تحقق من اتصال الإنترنت لخدمة التعرف الصوتي.")
                        }
                        else -> onOtherError()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) {
                        consecutiveErrors = 0
                        lastPartialText = ""
                        onResult(spoken, true)
                    }
                    if (keepListening) {
                        scheduleRestart(BASE_RETRY_MS)
                    } else {
                        onListeningChanged(false)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    // Partials are interim hypotheses the recognizer may revise;
                    // send the full interim text for live display only. Scoring
                    // must happen exactly once, on the final result.
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val fullPartial = matches?.firstOrNull().orEmpty()
                    if (fullPartial.isNotBlank() && fullPartial != lastPartialText) {
                        lastPartialText = fullPartial
                        onResult(fullPartial, false)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun beginSession() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            keepListening = false
            handler.removeCallbacks(restartRunnable)
            onListeningChanged(false)
        }
    }

    private companion object {
        const val BASE_RETRY_MS = 300L
        const val MAX_RETRY_MS = 3_000L
        const val MAX_CONSECUTIVE_ERRORS = 5
    }
}
