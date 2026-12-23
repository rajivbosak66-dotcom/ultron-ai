package com.arav.ai.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arav.ai.ui.theme.AravGold

/**
 * One screen that requests every runtime permission ARAV needs, then
 * deep-links to the two special-access settings pages Android requires for
 * Accessibility and Notification Listener (these can never be requested via
 * a normal runtime permission dialog - that's an OS design choice to keep
 * the user in control of such powerful access, and this app respects it).
 */
@Composable
fun PermissionsScreen(onAllGranted: () -> Unit) {
    val context = LocalContext.current

    val runtimePermissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var runtimeGranted by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results -> runtimeGranted = results.values.all { it } }

    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("ARAV needs a few permissions", color = AravGold, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text(
            "Microphone, contacts and calling are requested normally. " +
            "Screen reading and WhatsApp reading require two extra toggles " +
            "Android keeps behind their own settings screens for your safety.",
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        Button(onClick = { launcher.launch(runtimePermissions.toTypedArray()) }) {
            Text("1. Grant mic, contacts, calling")
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }) {
            Text("2. Enable ARAV in Accessibility")
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        }) {
            Text("3. Enable ARAV notification access")
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAllGranted) {
            Text("Done - continue")
        }
    }
}
