package com.arav.ai.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arav.ai.commandrouter.CommandRouter
import com.arav.ai.voice.SpeechRecognitionManager
import com.arav.ai.voice.TextToSpeechManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AravState { IDLE, LISTENING, THINKING, SPEAKING }

/**
 * Drives the on-screen orb + transcript when the app is in the foreground.
 * The background wake-word flow (AravForegroundService) runs independently
 * so ARAV keeps working when this screen isn't visible.
 */
class AravViewModel(application: Application) : AndroidViewModel(application) {

    private val speechManager = SpeechRecognitionManager(application)
    private val tts = TextToSpeechManager(application) { speaking ->
        _state.value = if (speaking) AravState.SPEAKING else AravState.IDLE
    }
    private val commandRouter = CommandRouter(application, tts)

    private val _state = MutableStateFlow(AravState.IDLE)
    val state: StateFlow<AravState> = _state.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    fun onMicTapped() {
        if (_state.value == AravState.LISTENING) return
        _state.value = AravState.LISTENING
        _transcript.value = ""

        speechManager.startListening(
            onPartial = { partial -> _transcript.value = partial },
            onFinal = { finalText ->
                _transcript.value = finalText
                _state.value = AravState.THINKING
                commandRouter.handle(finalText)
                // THINKING -> SPEAKING/IDLE is driven by the TTS state callback above
            },
            onError = { _state.value = AravState.IDLE }
        )
    }

    override fun onCleared() {
        tts.shutdown()
        speechManager.stop()
        super.onCleared()
    }
}
