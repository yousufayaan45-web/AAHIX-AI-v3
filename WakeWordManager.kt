package com.mohammedyousuf.aahix.wakeword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class WakeWordManager(
    private val context: Context,
    private val onWakeWordDetected: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private val isActive = AtomicBoolean(false)
    private val isPausedForLiveSession = AtomicBoolean(false)

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        if (isActive.getAndSet(true)) return
        isPausedForLiveSession.set(false)
        mainHandler.post { initAndStartRecognizer() }
    }

    fun pauseForLiveSession() {
        isPausedForLiveSession.set(true)
        mainHandler.post { destroyRecognizer() }
    }

    fun resumeAfterLiveSession() {
        if (!isActive.get()) return
        isPausedForLiveSession.set(false)
        mainHandler.postDelayed({
            if (isActive.get() && !isPausedForLiveSession.get()) {
                initAndStartRecognizer()
            }
        }, 450L)
    }

    fun stopListening() {
        isActive.set(false)
        isPausedForLiveSession.set(false)
        mainHandler.post { destroyRecognizer() }
    }

    private fun initAndStartRecognizer() {
        if (!isActive.get() || isPausedForLiveSession.get()) return
        destroyRecognizer()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                if (isActive.get() && !isPausedForLiveSession.get()) {
                    val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1200L else 600L
                    mainHandler.postDelayed({ initAndStartRecognizer() }, delay)
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (containsWakePhrase(matches)) {
                    pauseForLiveSession()
                    onWakeWordDetected()
                } else if (isActive.get() && !isPausedForLiveSession.get()) {
                    mainHandler.postDelayed({ initAndStartRecognizer() }, 350L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partials = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (containsWakePhrase(partials)) {
                    pauseForLiveSession()
                    onWakeWordDetected()
                }
            }
        })

        runCatching { recognizer.startListening(intent) }
    }

    private fun containsWakePhrase(phrases: List<String>): Boolean {
        return phrases.any { raw ->
            val clean = raw.lowercase(Locale.ROOT).replace(Regex("[^a-z\\s]"), " ")
            clean.contains("hey aahix") ||
                clean.contains("aahix") ||
                clean.contains("hey ahix") ||
                clean.contains("ahix")
        }
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}
