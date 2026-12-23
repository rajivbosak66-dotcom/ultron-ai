package com.arav.ai.actions

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens a web search for queries ARAV decides are better answered by
 * search than by the AI model directly (e.g. "search for nearest hospital").
 * Opens the device's default browser - no API key or scraping involved.
 */
class WebSearchManager(private val context: Context) {

    fun search(query: String) {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
