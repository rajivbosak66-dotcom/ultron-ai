package com.arav.ai.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Opens apps by spoken name, e.g. "open whatsapp", "open camera".
 * Uses PackageManager's launch intent resolver - no accessibility needed
 * just to open an app; AccessibilityService (separate file) is only for
 * navigating INSIDE an app once it's open.
 */
class AppLauncher(private val context: Context) {

    private val knownAliases = mapOf(
        "whatsapp" to "com.whatsapp",
        "camera" to "com.android.camera",
        "settings" to "com.android.settings",
        "chrome" to "com.android.chrome",
        "gmail" to "com.google.android.gm",
        "maps" to "com.google.android.apps.maps",
        "youtube" to "com.google.android.youtube",
        "phone" to "com.android.dialer",
        "messages" to "com.google.android.apps.messaging",
        "gallery" to "com.google.android.apps.photos"
    )

    fun openByName(spokenName: String): Boolean {
        val key = spokenName.lowercase().trim()
        val pm = context.packageManager

        knownAliases[key]?.let { pkg ->
            if (launchPackage(pm, pkg)) return true
        }

        // Fall back: search all installed launchable apps by label match
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launchIntent, 0)
        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase().contains(key)
        }
        return if (match != null) {
            launchPackage(pm, match.activityInfo.packageName)
        } else {
            false
        }
    }

    private fun launchPackage(pm: PackageManager, packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
