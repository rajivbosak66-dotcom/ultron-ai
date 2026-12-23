package com.arav.ai.voice

import android.content.Context

/**
 * HONEST LIMITATION, read before relying on this:
 *
 * True always-on, screen-off, near-zero-battery hotword detection (the kind
 * Google Assistant's "Hey Google" uses) runs on a dedicated low-power DSP
 * chip and that hardware path is reserved for the OEM's own assistant on
 * almost all phones. Third-party apps cannot register for it.
 *
 * What third-party apps CAN legitimately do:
 *  1. Run SpeechRecognizer continuously from a foreground service while the
 *     app/service is alive, checking every partial transcript for the wake
 *     phrase. This is what we implement below. It works reliably while the
 *     foreground service notification is showing, costs real battery/mic
 *     time, and can be paused by aggressive OEM battery managers (Xiaomi,
 *     OnePlus, etc. — user must allow "no restrictions" in battery settings).
 *  2. Integrate a dedicated offline wake-word engine such as Picovoice
 *     Porcupine (free tier available) for much lower power draw and higher
 *     accuracy than option 1. Left as a documented extension point below,
 *     not bundled here, since it needs a separate native SDK + model file.
 *
 * This class implements option 1 so the app is fully functional out of the
 * box with zero extra downloads.
 */
class WakeWordListener(
    context: Context,
    private val wakePhrase: String = "hey arav",
    private val onWakeWordDetected: () -> Unit
) {
    private val speechManager = SpeechRecognitionManager(context)
    private var isRunning = false

    fun start() {
        if (isRunning) return
        isRunning = true
        speechManager.startContinuousListening(
            onPartial = { text -> checkForWakeWord(text) },
            onFinal = { text -> checkForWakeWord(text) },
            onError = { /* swallow and let continuous mode auto-restart */ }
        )
    }

    fun stop() {
        isRunning = false
        speechManager.stop()
    }

    private fun checkForWakeWord(heard: String) {
        val normalized = heard.lowercase().trim()
        if (normalized.contains(wakePhrase)) {
            onWakeWordDetected()
        }
    }

    // --- Extension point for Picovoice Porcupine ---
    // 1. implementation("ai.picovoice:porcupine-android:3.0.*")
    // 2. Train a free custom "Hey Arav" .ppn model at console.picovoice.ai
    // 3. Replace start()/stop() above with a PorcupineManager instance that
    //    calls onWakeWordDetected() from its wake-word callback.
    // Doing this drops battery use dramatically and removes the network/
    // Google-speech-service dependency SpeechRecognizer has.
}
