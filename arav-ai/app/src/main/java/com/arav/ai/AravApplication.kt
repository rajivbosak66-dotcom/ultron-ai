package com.arav.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

/**
 * Application entry point. Creates the notification channel the
 * foreground service needs on Android 8+ (required, not optional).
 */
class AravApplication : Application() {

    companion object {
        const val CHANNEL_ID = "arav_voice_channel"
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ARAV Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when ARAV is actively listening"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
