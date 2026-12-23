package com.arav.ai

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arav.ai.service.AravForegroundService
import com.arav.ai.ui.OrbVisualizer
import com.arav.ai.ui.PermissionsScreen
import com.arav.ai.ui.theme.AravGold
import com.arav.ai.ui.theme.AravTextMuted
import com.arav.ai.viewmodel.AravState
import com.arav.ai.viewmodel.AravViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            com.arav.ai.ui.theme.AravTheme {
                var permissionsDone by remember { mutableStateOf(false) }
                if (permissionsDone) {
                    HomeScreen(onStartBackgroundService = { startAravService() })
                } else {
                    PermissionsScreen(onAllGranted = { permissionsDone = true })
                }
            }
        }
    }

    private fun startAravService() {
        val intent = Intent(this, AravForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}

@Composable
fun HomeScreen(onStartBackgroundService: () -> Unit) {
    val viewModel: AravViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val transcript by viewModel.transcript.collectAsState()
    var serviceStarted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Text("ARAV", color = AravGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = when (state) {
                AravState.IDLE -> "Tap the orb and speak"
                AravState.LISTENING -> "Listening..."
                AravState.THINKING -> "Thinking..."
                AravState.SPEAKING -> "Speaking..."
            },
            color = AravTextMuted
        )

        Spacer(Modifier.weight(1f))

        OrbVisualizer(
            state = state,
            modifier = Modifier.clickable { viewModel.onMicTapped() }
        )

        Spacer(Modifier.height(24.dp))
        if (transcript.isNotBlank()) {
            Text("\"$transcript\"", color = AravGold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(onClick = {
            onStartBackgroundService()
            serviceStarted = true
        }) {
            Text(if (serviceStarted) "Background listening is ON" else "Start background \"Hey Arav\" listening")
        }
        Spacer(Modifier.height(24.dp))
    }
}
