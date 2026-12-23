package com.arav.ai.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.arav.ai.AravApplication
import com.arav.ai.MainActivity
import com.arav.ai.R
import com.arav.ai.commandrouter.CommandRouter
import com.arav.ai.voice.TextToSpeechManager
import com.arav.ai.voice.WakeWordListener

/**
 * Keeps ARAV listening for "Hey Arav" while the app isn't in the foreground.
 * Must run as a foreground service with a visible notification - Android
 * requires this for any background microphone use since Android 9+, and it
 * is the honest, policy-compliant way to do it (no hidden background mic
 * access is possible or should be attempted).
 */
class AravForegroundService : Service() {

    private lateinit var wakeWordListener: WakeWordListener
    private lateinit var tts: TextToSpeechManager
    private lateinit var commandRouter: CommandRouter

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeechManager(this)
        commandRouter = CommandRouter(this, tts)

        wakeWordListener = WakeWordListener(this) {
            wakeWordListener.stop()
            tts.speak("Yes?")
            commandRouter.listenForCommandAndExecute {
                wakeWordListener.start()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        wakeWordListener.start()
        return START_STICKY
    }

    override fun onDestroy() {
        wakeWordListener.stop()
        tts.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, AravApplication.CHANNEL_ID)
            .setContentTitle(getString(R.string.foreground_service_notification_title))
            .setContentText(getString(R.string.foreground_service_notification_text))
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
    }
}
