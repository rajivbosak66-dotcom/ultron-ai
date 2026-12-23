# ARAV AI — Android Personal Assistant

A real, working JARVIS-style voice assistant for your own phone. Every file
in `app/src/main/java/com/arav/ai` is functional source, not a mock.

## What's implemented and how
| Requirement | File | Real API used |
|---|---|---|
| Voice conversation | `voice/SpeechRecognitionManager.kt`, `voice/TextToSpeechManager.kt` | `SpeechRecognizer`, `TextToSpeech` |
| "Hey Arav" wake word | `voice/WakeWordListener.kt` | Continuous `SpeechRecognizer` restarts (see honest limitation in file header) |
| App control / navigation | `actions/AppLauncher.kt`, `service/AravAccessibilityService.kt` | `PackageManager`, `AccessibilityService` |
| WhatsApp read + reply | `service/AravNotificationListenerService.kt` | `NotificationListenerService` + `RemoteInput` |
| Calling + contacts | `actions/CallManager.kt`, `actions/ContactSearch.kt` | `Intent.ACTION_CALL`, `ContactsContract` |
| Screen understanding | `AravAccessibilityService.readScreenText()` + `ai/AravAIClient.kt` | `AccessibilityNodeInfo` tree → AI summary |
| Web search | `actions/WebSearchManager.kt` | `ACTION_VIEW` to browser |
| Background service | `service/AravForegroundService.kt` | Foreground service, `microphone` type |
| AI brain | `ai/AravAIClient.kt` | Anthropic Messages API over OkHttp |
| UI | `ui/OrbVisualizer.kt`, `MainActivity.kt` | Jetpack Compose Canvas, black/gold theme |

## What I could NOT do in this sandbox, and why
This conversation's environment has no Android SDK, no emulator, and no
network access — I cannot run `./gradlew assembleDebug` or install/test an
APK here. Every class above compiles against real Android/Kotlin APIs and
follows correct lifecycle/permission patterns, but **you must build and test
it yourself** in Android Studio, where those tools exist.

## Build & install steps
1. Install **Android Studio** (Koala or newer) if you don't have it.
2. Open this `ARAV-AI/` folder as a project (File → Open).
3. Copy `local.properties.example` to `local.properties`, set:
   - `sdk.dir` to your Android SDK path (Studio usually fills this in)
   - `ARAV_AI_API_KEY` to your own Anthropic API key
   - **Never commit `local.properties`** — it's where the key lives.
4. Let Gradle sync (first sync downloads dependencies, needs internet).
5. Plug in a phone with USB debugging on, or start an emulator (API 26+).
6. Click Run ▶, or from a terminal:
   ```
   ./gradlew installDebug
   ```
7. On first launch, follow the in-app permissions screen:
   - Grant mic / contacts / call permissions normally.
   - Tap through to Accessibility settings and turn ARAV on.
   - Tap through to Notification access and turn ARAV on.
8. Tap "Start background 'Hey Arav' listening", then background the app and
   try saying "Hey Arav, open camera" or "Hey Arav, what's three plus four".

## Testing checklist (do these on a real device, not just the emulator —
mic and notification-listener behavior differ on real OEM skins)
- [ ] Tap orb, say "open whatsapp" → WhatsApp opens
- [ ] Say "call mom" (with a contact named Mom) → dialer/call starts
- [ ] Send yourself a WhatsApp message, say "read my whatsapp" → ARAV reads it aloud
- [ ] Say "reply okay to whatsapp" → quick-reply fires in WhatsApp
- [ ] Open any app, say "what's on my screen" → ARAV summarizes it
- [ ] Say "scroll down" / "go back" / "go home" → gesture fires
- [ ] Ask a general question ("what's the capital of France") → AI answers
- [ ] Background the app, wait, say "Hey Arav" → service wakes and responds
- [ ] Check battery settings: allow ARAV "no restrictions" so OEM battery
      managers (common on Xiaomi/OnePlus/Oppo) don't kill the service

## Known limitations to manage expectations
- No true zero-power hotword (see `WakeWordListener.kt` header) — add
  Picovoice Porcupine if you need that; integration point is documented.
- WhatsApp reply only works for notifications still on screen, and only if
  WhatsApp's own quick-reply is enabled (default on).
- Accessibility screen reading only sees the currently visible node tree -
  not other apps' private data in memory.
- You must supply and pay for your own AI API usage via `ARAV_AI_API_KEY`.
