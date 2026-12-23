package com.arav.ai.commandrouter

import android.content.Context
import com.arav.ai.actions.AppLauncher
import com.arav.ai.actions.CallManager
import com.arav.ai.actions.WebSearchManager
import com.arav.ai.ai.AravAIClient
import com.arav.ai.service.AravAccessibilityService
import com.arav.ai.service.AravNotificationListenerService
import com.arav.ai.voice.SpeechRecognitionManager
import com.arav.ai.voice.TextToSpeechManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The decision layer: takes one recognized utterance and decides whether
 * it's a direct device command (deterministic, no AI call needed - faster
 * and works offline) or a general question that should go to AravAIClient.
 *
 * This keeps "control my phone" fast and reliable (pattern match, instant),
 * and "ask it anything" smart (falls through to the AI model).
 */
class CommandRouter(
    private val context: Context,
    private val tts: TextToSpeechManager
) {
    private val appLauncher = AppLauncher(context)
    private val callManager = CallManager(context)
    private val webSearch = WebSearchManager(context)
    private val aiClient = AravAIClient()
    private val speechManager = SpeechRecognitionManager(context)
    private val scope = CoroutineScope(Dispatchers.Main)

    /** Listens for one spoken command, executes it, then calls onDone. */
    fun listenForCommandAndExecute(onDone: () -> Unit) {
        speechManager.startListening(
            onFinal = { heard ->
                handle(heard)
                onDone()
            },
            onError = { onDone() }
        )
    }

    fun handle(heard: String) {
        val text = heard.lowercase().trim()

        when {
            text.startsWith("open ") -> {
                val appName = text.removePrefix("open ").trim()
                val opened = appLauncher.openByName(appName)
                tts.speak(if (opened) "Opening $appName" else "I couldn't find $appName")
            }

            text.startsWith("call ") -> {
                val contactName = text.removePrefix("call ").trim()
                when (callManager.callByName(contactName)) {
                    is CallManager.CallResult.Dialed -> tts.speak("Calling $contactName")
                    is CallManager.CallResult.OpenedDialer -> tts.speak("I've opened the dialer for $contactName, grant call permission so I can dial directly next time")
                    CallManager.CallResult.ContactNotFound -> tts.speak("I couldn't find $contactName in your contacts")
                }
            }

            text.startsWith("search for ") || text.startsWith("search ") -> {
                val query = text.removePrefix("search for ").removePrefix("search ").trim()
                webSearch.search(query)
                tts.speak("Searching for $query")
            }

            text.contains("whatsapp") && (text.contains("read") || text.contains("latest message")) -> {
                val message = AravNotificationListenerService.instance?.describeLatestMessage()
                tts.speak(message ?: "You have no new WhatsApp messages on screen")
            }

            text.startsWith("reply ") && text.contains("whatsapp") -> {
                // e.g. "reply on time to whatsapp"
                val replyText = text
                    .removePrefix("reply ")
                    .substringBefore(" to whatsapp")
                    .substringBefore(" on whatsapp")
                    .trim()
                val sent = AravNotificationListenerService.instance
                    ?.replyToLatestMessage(replyText) ?: false
                tts.speak(if (sent) "Sent" else "I couldn't find a WhatsApp message to reply to")
            }

            text.contains("what's on my screen") || text.contains("what is on my screen") || text.contains("read my screen") -> {
                val screenText = AravAccessibilityService.instance?.readScreenText()
                if (screenText.isNullOrBlank()) {
                    tts.speak("I can't read the screen - make sure ARAV's accessibility service is turned on")
                } else {
                    scope.launch {
                        val summary = aiClient.ask(
                            "Briefly summarize what this screen shows, in one sentence: $screenText"
                        )
                        tts.speak(summary)
                    }
                }
            }

            text == "scroll down" -> AravAccessibilityService.instance?.scroll("down")
            text == "scroll up" -> AravAccessibilityService.instance?.scroll("up")
            text == "go back" -> AravAccessibilityService.instance?.goBack()
            text == "go home" -> AravAccessibilityService.instance?.goHome()

            text.startsWith("tap ") -> {
                val label = text.removePrefix("tap ").trim()
                val tapped = AravAccessibilityService.instance?.tapByLabel(label) ?: false
                if (!tapped) tts.speak("I couldn't find \"$label\" on screen")
            }

            else -> {
                // Fall through to the AI model for anything that isn't a
                // recognized device command.
                scope.launch {
                    val reply = try {
                        aiClient.ask(heard)
                    } catch (e: Exception) {
                        "Sorry, I couldn't reach the AI service: ${e.message}"
                    }
                    tts.speak(reply)
                }
            }
        }
    }
}
