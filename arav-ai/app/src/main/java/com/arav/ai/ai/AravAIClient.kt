package com.arav.ai.ai

import com.arav.ai.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * Talks to Anthropic's Messages API for ARAV's conversational brain.
 * The API key is read from BuildConfig, which is generated at build time
 * from local.properties -> NEVER hardcode a key in this file.
 *
 * Swap the model/baseUrl/headers below if you want to point this at a
 * different provider instead; the rest of the app only depends on
 * AravAIClient.ask(), not on Anthropic specifically.
 */
class AravAIClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val history = mutableListOf<Pair<String, String>>() // role to content

    suspend fun ask(
        userText: String,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT
    ): String = suspendCoroutine { cont ->
        history.add("user" to userText)

        val messages = JSONArray()
        history.takeLast(20).forEach { (role, content) ->
            messages.put(JSONObject().put("role", role).put("content", content))
        }

        val body = JSONObject().apply {
            put("model", "claude-sonnet-4-6")
            put("max_tokens", 500)
            put("system", systemPrompt)
            put("messages", messages)
        }

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", BuildConfig.ARAV_AI_API_KEY)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                cont.resumeWithException(e)
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        cont.resumeWithException(
                            IOException("AI API error ${res.code}: ${res.body?.string()}")
                        )
                        return
                    }
                    val json = JSONObject(res.body?.string().orEmpty())
                    val text = json.optJSONArray("content")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        .orEmpty()
                    history.add("assistant" to text)
                    cont.resume(text)
                }
            }
        })
    }

    fun clearHistory() = history.clear()

    companion object {
        const val DEFAULT_SYSTEM_PROMPT = """
You are ARAV, a concise voice-first personal assistant running on the
user's own Android phone. Replies are spoken aloud by text-to-speech, so:
keep answers short (1-3 sentences unless asked for detail), never use
markdown, bullet points, or emoji, and speak naturally like a calm,
capable assistant - think JARVIS, not a chatbot.
"""
    }
}
