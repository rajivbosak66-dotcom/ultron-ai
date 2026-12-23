package com.arav.ai.actions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

/**
 * Places calls by contact name. Requires CALL_PHONE (dangerous permission,
 * must be granted at runtime) to dial directly; falls back to ACTION_DIAL
 * (opens dialer pre-filled, user taps call) if that permission is denied -
 * this always works with zero permissions, so the feature never hard-fails.
 */
class CallManager(private val context: Context) {

    fun callByName(name: String): CallResult {
        val number = ContactSearch(context).findPhoneNumberByName(name)
            ?: return CallResult.ContactNotFound

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return if (hasCallPermission) CallResult.Dialed(number) else CallResult.OpenedDialer(number)
    }

    sealed class CallResult {
        data class Dialed(val number: String) : CallResult()
        data class OpenedDialer(val number: String) : CallResult()
        object ContactNotFound : CallResult()
    }
}
