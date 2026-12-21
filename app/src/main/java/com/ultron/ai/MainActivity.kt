package com.ultron.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

/// Ultron AI - voice assistant.
/// Orb dabao, bolo "Hey Ultron, ..." - jawab girl voice mein milega.
class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var statusText: TextView
    private lateinit var jawabText: TextView
    private lateinit var keyInput: EditText
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private val history = mutableListOf<Pair<String, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        jawabText = findViewById(R.id.jawabText)
        keyInput = findViewById(R.id.keyInput)

        val prefs = getSharedPreferences("ultron", MODE_PRIVATE)
        keyInput.setText(prefs.getString("groq_key", ""))
        findViewById<Button>(R.id.saveKeyButton).setOnClickListener {
            prefs.edit().putString("groq_key", keyInput.text.toString().trim()).apply()
            Toast.makeText(this, "Key save ho gayi", Toast.LENGTH_SHORT).show()
        }

        tts = TextToSpeech(this, this)
        findViewById<Button>(R.id.orbButton).setOnClickListener { sunnaShuru() }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            // Girl voice: female voice dhoondho
            tts?.voices?.firstOrNull {
                it.locale.language == "hi" && it.name.contains("female", ignoreCase = true)
            }?.let { tts?.voice = it }
            tts?.setPitch(1.05f)
            tts?.setSpeechRate(0.95f)
        }
    }

    private fun bolo(text: String) {
        jawabText.text = text
        tts?.speak(text.replace("*", "").replace("#", ""),
            TextToSpeech.QUEUE_FLUSH, null, "ultron")
    }

    private fun sunnaShuru() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: return
                sawalAaya(text)
            }
            override fun onPartialResults(partial: Bundle?) {
                statusText.text = partial
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: "Sun rahi hoon…"
            }
            override fun onError(error: Int) { statusText.text = "Dobara bolo" }
            override fun onReadyForSpeech(params: Bundle?) { statusText.text = "Sun rahi hoon…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { statusText.text = "Soch rahi hoon…" }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(intent)
    }

    private fun sawalAaya(raw: String) {
        var sawal = raw.trim()
        val lower = sawal.lowercase()
        if (lower.contains("band karo")) { bolo("Theek hai, band ho rahi hoon."); return }
        for (wake in listOf("hey ultron", "ultron")) {
            if (lower.startsWith(wake)) {
                sawal = sawal.drop(wake.length).trim(' ', ',')
                break
            }
        }
        if (sawal.isEmpty()) { bolo("Haan, bolo?"); sunnaShuru(); return }

        // Voice commands: apps kholo
        when {
            lower.contains("whatsapp") -> { appKholo("com.whatsapp", "WhatsApp khol rahi hoon"); return }
            lower.contains("youtube") -> { appKholo("com.google.android.youtube", "YouTube khol rahi hoon"); return }
            lower.contains("camera") -> {
                bolo("Camera khol rahi hoon")
                startActivity(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)); return
            }
            lower.contains("call karo") -> {
                val number = sawal.filter { it.isDigit() || it == '+' }
                if (number.isNotEmpty()) {
                    bolo("Call kar rahi hoon")
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                } else bolo("Number bolo, call kar dungi")
                return
            }
            lower.contains("search karo") -> {
                val query = sawal.substringAfter("search karo").trim()
                bolo("Search kar rahi hoon")
                startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))))
                return
            }
        }
        groqSeJawab(sawal)
    }

    private fun appKholo(packageName: String, message: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) { bolo(message); startActivity(intent) }
        else bolo("Ye app phone mein nahi mili")
    }

    private fun groqSeJawab(sawal: String) {
        val key = getSharedPreferences("ultron", MODE_PRIVATE)
            .getString("groq_key", "") ?: ""
        if (key.isEmpty()) { bolo("Pehle neeche Groq API key daal kar save karo"); return }
        statusText.text = "Soch rahi hoon…"
        thread {
            try {
                val messages = JSONArray()
                messages.put(JSONObject().put("role", "system").put("content",
                    "Tum Ultron ho, dost jaisi ladki AI assistant. Hinglish mein chhota, natural, feeling wala jawab do."))
                history.takeLast(10).forEach { (role, content) ->
                    messages.put(JSONObject().put("role", role).put("content", content))
                }
                messages.put(JSONObject().put("role", "user").put("content", sawal))

                val body = JSONObject()
                    .put("model", "llama-3.3-70b-versatile")
                    .put("messages", messages)

                val conn = URL("https://api.groq.com/openai/v1/chat/completions")
                    .openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "Bearer $key")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.write(body.toString().toByteArray())

                val response = conn.inputStream.bufferedReader().readText()
                val jawab = JSONObject(response)
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")

                history.add("user" to sawal)
                history.add("assistant" to jawab)
                runOnUiThread { statusText.text = "Hey Ultron bolo"; bolo(jawab) }
            } catch (e: Exception) {
                runOnUiThread { bolo("Jawab nahi aaya. Internet aur API key check karo") }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        recognizer?.destroy()
        super.onDestroy()
    }
}
