package com.arav.ai.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Reads WhatsApp (and other) notifications and can send a reply through the
 * notification's own "Quick reply" RemoteInput action - the exact mechanism
 * WhatsApp itself exposes for Wear OS / Android Auto / Tasker-style replies.
 * We are not reverse-engineering WhatsApp or scraping its UI; we're using a
 * public Android notification API that WhatsApp opts into on purpose.
 *
 * Caveats to be upfront about:
 *  - Only notifications currently ON SCREEN (not yet dismissed) can be
 *    replied to this way; there's no API to fetch WhatsApp's full chat
 *    history, by design (that would be a serious privacy hole).
 *  - WhatsApp must have "quick reply from notification" enabled in its own
 *    settings (it is by default).
 *  - The user must manually turn this app's listener on in
 *    Settings > Apps > Special access > Notification access - like
 *    accessibility, Android will not let an app grant this to itself.
 */
class AravNotificationListenerService : NotificationListenerService() {

    companion object {
        var instance: AravNotificationListenerService? = null
            private set
        const val WHATSAPP_PACKAGE = "com.whatsapp"

        /** Latest unread message per conversation key (sender/title), newest wins. */
        val latestMessages = mutableMapOf<String, PendingWhatsAppMessage>()
    }

    data class PendingWhatsAppMessage(
        val sender: String,
        val text: String,
        val sbn: StatusBarNotification
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != WHATSAPP_PACKAGE) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() || text.isBlank()) return

        latestMessages[title] = PendingWhatsAppMessage(title, text, sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == WHATSAPP_PACKAGE) {
            val title = sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            latestMessages.remove(title)
        }
    }

    /** Returns "<sender>: <message>" for the most recent unread WhatsApp message, or null. */
    fun describeLatestMessage(): String? {
        val latest = latestMessages.values.maxByOrNull { it.sbn.postTime } ?: return null
        return "${latest.sender} says: ${latest.text}"
    }

    /**
     * Sends replyText through WhatsApp's own quick-reply RemoteInput action,
     * for the most recent message, or for a specific sender if given.
     * Returns true only if a matching reply action was actually found+fired.
     */
    fun replyToLatestMessage(replyText: String, fromSender: String? = null): Boolean {
        val target = if (fromSender != null) {
            latestMessages[fromSender]
        } else {
            latestMessages.values.maxByOrNull { it.sbn.postTime }
        } ?: return false

        val action = target.sbn.notification.actions
            ?.firstOrNull { it.remoteInputs != null }
            ?: return false

        val remoteInput = action.remoteInputs.firstOrNull() ?: return false

        val intent = Intent()
        val bundle = android.os.Bundle()
        bundle.putCharSequence(remoteInput.resultKey, replyText)
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, bundle)

        return try {
            action.actionIntent.send(this, 0, intent)
            latestMessages.remove(target.sender)
            true
        } catch (e: Exception) {
            false
        }
    }
}
