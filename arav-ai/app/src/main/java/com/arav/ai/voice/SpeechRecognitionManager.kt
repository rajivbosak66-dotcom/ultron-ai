package com.arav.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Wraps Android's on-device SpeechRecognizer.
 * - startListening(): one recognition pass, returns final text via onResult.
 * - startContinuousListening(): auto-restarts after each pass/timeout, used
 *   by the wake-word listener and by "keep listening" conversation mode.
 *
 * Real constraint (be honest about this): SpeechRecognizer requires either
 * Google's on-device speech service or network connectivity for cloud
 * recognition. It is NOT a zero-power, screen-off hotword engine — see
 * WakeWordListener.kt for what that means in practice.
 */
class SpeechRecognitionManager(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var continuousMode = false

    fun startListening(
        onPartial: (String) -> Unit = {},
        onFinal: (String) -> Unit,
        onError: (Int) -> Unit = {}
    ) {
        continuousMode = false
        listenOnce(onPartial, onFinal, onError)
    }

    fun startContinuousListening(
        onPartial: (String) -> Unit = {},
        onFinal: (String) -> Unit,
        onError: (Int) -> Unit = {}
    ) {
        continuousMode = true
        listenOnce(onPartial, onFinal, onError)
    }

    fun stop() {
        continuousMode = false
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
    }

    private fun listenOnce(
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (Int) -> Unit
    ) {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    onError(error)
                    if (continuousMode) listenOnce(onPartial, onFinal, onError)
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) onFinal(text)
                    if (continuousMode) listenOnce(onPartial, onFinal, onError)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) onPartial(text)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }
        recognizer?.startListening(intent)
    }
}
