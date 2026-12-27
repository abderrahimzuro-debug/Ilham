package com.ilham.app.tasmee

import android.content.Context
import android.content.Intent
import android.os.Bundle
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

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onErrorMessage("خدمة التعرف على الصوت غير متوفرة على هذا الجهاز.")
            return
        }
        keepListening = true
        lastPartialText = ""
        ensureRecognizer()
        beginSession()
    }

    fun stop() {
        keepListening = false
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

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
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
                            // Continuous Tasmee: restart seamlessly after brief pause.
                            beginSession()
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            keepListening = false
                            onListeningChanged(false)
                            onErrorMessage("يرجى السماح بصلاحية الميكروفون للتسميع.")
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            keepListening = false
                            onListeningChanged(false)
                            onErrorMessage("تحقق من اتصال الإنترنت لخدمة التعرف الصوتي.")
                        }
                        else -> beginSession()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) {
                        lastPartialText = ""
                        onResult(spoken, true)
                    }
                    if (keepListening) {
                        beginSession()
                    } else {
                        onListeningChanged(false)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val fullPartial = matches?.firstOrNull().orEmpty()
                    if (fullPartial.isNotBlank() && fullPartial != lastPartialText) {
                        val newPart = if (fullPartial.startsWith(lastPartialText)) {
                            fullPartial.removePrefix(lastPartialText).trim()
                        } else {
                            fullPartial
                        }
                        lastPartialText = fullPartial
                        if (newPart.isNotBlank()) {
                            onResult(newPart, false)
                        }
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
            onListeningChanged(false)
        }
    }
}
